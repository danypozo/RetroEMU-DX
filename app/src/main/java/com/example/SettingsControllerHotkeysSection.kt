package com.example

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Gamepad
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

@Composable
fun ControllerProfilesAndHotkeysSection(
    state: EmulatorState,
    hotkeyButtonKeyCode: Int = state.hotkeyButtonKeyCode,
    hotkeyMappingsJson: String? = state.hotkeyMappingsJson,
    onSetHotkeyButton: (Int) -> Unit = {},
    onSetHotkeyAction: (String, Int) -> Unit = { _, _ -> },
    onResetHotkeyMappings: () -> Unit = {}
) {
    var capturingTarget by remember { mutableStateOf<String?>(null) } // "HOTKEY_ACTIVATOR" or HOTKEY_ACTION_*
    var captureCountdown by remember { mutableIntStateOf(5) }
    var expandedActivatorDropdown by remember { mutableStateOf(false) }
    var expandedActionDropdown by remember { mutableStateOf<String?>(null) }

    val selectableButtons = remember { KeyMappingManager.getSelectableGamepadButtonOptions() }
    val currentHotkeyMap = remember(hotkeyMappingsJson, state.hotkeyMappingsJson) {
        KeyMappingManager.getAllHotkeyActions()
    }

    val hotkeyActionEntries = remember {
        listOf(
            Triple(KeyMappingManager.HOTKEY_ACTION_SAVE_STATE, "💾 Guardar Estado", "Guarda en la ranura activa"),
            Triple(KeyMappingManager.HOTKEY_ACTION_LOAD_STATE, "📂 Cargar Estado", "Carga la ranura activa"),
            Triple(KeyMappingManager.HOTKEY_ACTION_PAUSE_MENU, "⏸️ Menú Rápido / Pausa", "Abre el menú de emulación"),
            Triple(KeyMappingManager.HOTKEY_ACTION_REWIND, "⏪ Rebobinar (Rewind)", "Alterna rebobinado"),
            Triple(KeyMappingManager.HOTKEY_ACTION_TURBO, "⚡ Modo Turbo", "Alterna avance rápido"),
            Triple(KeyMappingManager.HOTKEY_ACTION_SLOT_UP, "🔼 Ranura +1", "Siguiente ranura de guardado"),
            Triple(KeyMappingManager.HOTKEY_ACTION_SLOT_DOWN, "🔽 Ranura -1", "Ranura de guardado anterior")
        )
    }

    LaunchedEffect(capturingTarget) {
        val target = capturingTarget
        if (target != null) {
            captureCountdown = 5
            KeyMappingManager.startCapture { capturedCode ->
                if (target == "HOTKEY_ACTIVATOR") {
                    onSetHotkeyButton(capturedCode)
                } else {
                    onSetHotkeyAction(target, capturedCode)
                }
                capturingTarget = null
            }
            while (captureCountdown > 0 && capturingTarget == target) {
                delay(1000L)
                captureCountdown -= 1
            }
            if (captureCountdown <= 0 && capturingTarget == target) {
                KeyMappingManager.stopCapture()
                capturingTarget = null
            }
        } else {
            KeyMappingManager.stopCapture()
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            if (capturingTarget != null) {
                KeyMappingManager.stopCapture()
            }
        }
    }

    val activatorLabel = remember(hotkeyButtonKeyCode, selectableButtons) {
        selectableButtons.firstOrNull { it.first == hotkeyButtonKeyCode }?.second
            ?: KeyMappingManager.getKeyName(hotkeyButtonKeyCode)
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFF282C37)),
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, Color(0xFFB48EAD))
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Gamepad, contentDescription = null, tint = Color(0xFFB48EAD), modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            "🎮 Mandos y Atajos (Hotkeys)",
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFECEFF4),
                            fontSize = 13.sp
                        )
                        Text(
                            "Define el botón Hotkey manualmente y asigna cada acción con desplegables",
                            fontSize = 10.sp,
                            color = Color(0xFFD8DEE9)
                        )
                    }
                }
                OutlinedButton(
                    onClick = {
                        capturingTarget = null
                        KeyMappingManager.stopCapture()
                        onResetHotkeyMappings()
                    },
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFEBCB8B)),
                    border = BorderStroke(1.dp, Color(0xFFEBCB8B).copy(alpha = 0.65f)),
                    shape = RoundedCornerShape(6.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                    modifier = Modifier
                        .height(30.dp)
                        .testTag("reset_hotkeys_button")
                ) {
                    Icon(Icons.Default.Restore, contentDescription = null, modifier = Modifier.size(13.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Restablecer", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
            }

            Surface(
                color = Color(0xFF3B4252),
                shape = RoundedCornerShape(6.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Perfil Mando Activo:", fontSize = 11.sp, color = Color(0xFFD8DEE9))
                    Text(
                        text = KeyMappingManager.detectedControllerProfileName,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFA3BE8C),
                        fontSize = 11.sp
                    )
                }
            }

            // Active physical button capture banner
            if (capturingTarget != null) {
                val targetLabel = if (capturingTarget == "HOTKEY_ACTIVATOR") {
                    "Botón Activador Hotkey"
                } else {
                    hotkeyActionEntries.firstOrNull { it.first == capturingTarget }?.second ?: "Acción Hotkey"
                }
                Surface(
                    color = Color(0xFF3B4252),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.5.dp, Color(0xFF88C0D0)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "🎮 Pulsa el botón físico para: $targetLabel (${captureCountdown}s)",
                            color = Color(0xFF88C0D0),
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.5.sp,
                            textAlign = TextAlign.Center
                        )
                        LinearProgressIndicator(
                            progress = { captureCountdown / 5f },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .clip(RoundedCornerShape(2.dp)),
                            color = if (captureCountdown <= 2) Color(0xFFBF616A) else Color(0xFF88C0D0),
                            trackColor = Color(0xFF2E3440)
                        )
                        OutlinedButton(
                            onClick = {
                                KeyMappingManager.stopCapture()
                                capturingTarget = null
                            },
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFBF616A)),
                            border = BorderStroke(1.dp, Color(0xFFBF616A)),
                            shape = RoundedCornerShape(6.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 2.dp),
                            modifier = Modifier.height(30.dp)
                        ) {
                            Text("Cancelar captura", fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // 1. Hotkey Activator Button Configuration (Manual Capture + Dropdown)
            Surface(
                color = Color(0xFF1E222A),
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, Color(0xFF88C0D0).copy(alpha = 0.6f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "🔑 Botón Activador de Hotkey (Mantener pulsado):",
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.5.sp,
                        color = Color(0xFF88C0D0)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Dropdown selector for Hotkey button
                        Box(modifier = Modifier.weight(1f)) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = Color(0xFF2E3440),
                                border = BorderStroke(1.dp, Color(0xFF88C0D0)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { expandedActivatorDropdown = true }
                                    .testTag("hotkey_activator_dropdown")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 9.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (capturingTarget == "HOTKEY_ACTIVATOR") "PULSA BOTÓN..." else activatorLabel,
                                        color = if (capturingTarget == "HOTKEY_ACTIVATOR") Color(0xFFA3BE8C) else Color(0xFFECEFF4),
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.5.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Icon(
                                        Icons.Default.ArrowDropDown,
                                        contentDescription = "Elegir botón Hotkey",
                                        tint = Color(0xFF88C0D0),
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }

                            DropdownMenu(
                                expanded = expandedActivatorDropdown,
                                onDismissRequest = { expandedActivatorDropdown = false },
                                modifier = Modifier
                                    .background(Color(0xFF2E3440))
                                    .heightIn(max = 280.dp)
                            ) {
                                selectableButtons.forEach { (code, label) ->
                                    val isSelected = code == hotkeyButtonKeyCode
                                    DropdownMenuItem(
                                        text = {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Text(
                                                    text = label,
                                                    color = if (isSelected) Color(0xFF88C0D0) else Color(0xFFECEFF4),
                                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                                    fontSize = 12.sp
                                                )
                                                if (isSelected) {
                                                    Icon(
                                                        Icons.Default.Check,
                                                        contentDescription = null,
                                                        tint = Color(0xFFA3BE8C),
                                                        modifier = Modifier.size(15.dp)
                                                    )
                                                }
                                            }
                                        },
                                        onClick = {
                                            expandedActivatorDropdown = false
                                            onSetHotkeyButton(code)
                                        }
                                    )
                                }
                            }
                        }

                        // Manual physical capture button
                        Button(
                            onClick = {
                                capturingTarget = if (capturingTarget == "HOTKEY_ACTIVATOR") null else "HOTKEY_ACTIVATOR"
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (capturingTarget == "HOTKEY_ACTIVATOR") Color(0xFFBF616A) else Color(0xFF5E81AC)
                            ),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            modifier = Modifier
                                .height(38.dp)
                                .testTag("hotkey_activator_capture_btn")
                        ) {
                            Icon(Icons.Default.Keyboard, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (capturingTarget == "HOTKEY_ACTIVATOR") "Cancelar" else "Definir",
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // 2. Action Assignments via Dropdowns + Quick Capture
            val activatorShort = if (hotkeyButtonKeyCode == 0) "Desactivado" else KeyMappingManager.getKeyName(hotkeyButtonKeyCode)
            Text(
                text = "⌨️ Acciones con Hotkey (Mantén $activatorShort + Botón asignado):",
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
                color = Color(0xFFEBCB8B)
            )

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                hotkeyActionEntries.forEach { (actionKey, title, subtitle) ->
                    val assignedCode = currentHotkeyMap[actionKey] ?: KeyMappingManager.getHotkeyActionKeyCode(actionKey)
                    val assignedLabel = selectableButtons.firstOrNull { it.first == assignedCode }?.second
                        ?: KeyMappingManager.getKeyName(assignedCode)
                    val isCapturingThis = capturingTarget == actionKey
                    val isExpandedThis = expandedActionDropdown == actionKey

                    Surface(
                        color = if (isCapturingThis) Color(0xFF3B4252) else Color(0xFF1E222A),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(
                            1.dp,
                            if (isCapturingThis) Color(0xFFA3BE8C) else Color(0xFF434C5E)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 7.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = title,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.5.sp,
                                    color = Color(0xFFECEFF4),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (hotkeyButtonKeyCode != 0 && assignedCode != 0) {
                                        "$activatorShort + ${KeyMappingManager.getKeyName(assignedCode)}"
                                    } else {
                                        subtitle
                                    },
                                    fontSize = 9.5.sp,
                                    color = if (assignedCode == 0 || hotkeyButtonKeyCode == 0) Color(0xFF81A1C1) else Color(0xFFA3BE8C),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Spacer(modifier = Modifier.width(6.dp))

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                // Dropdown to select button for this action
                                Box {
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = Color(0xFF2E3440),
                                        border = BorderStroke(1.dp, if (isCapturingThis) Color(0xFFA3BE8C) else Color(0xFF88C0D0)),
                                        modifier = Modifier
                                            .widthIn(min = 110.dp, max = 148.dp)
                                            .clickable { expandedActionDropdown = actionKey }
                                            .testTag("hotkey_action_dropdown_$actionKey")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = if (isCapturingThis) "PULSA..." else assignedLabel,
                                                color = if (isCapturingThis) Color(0xFFA3BE8C) else Color(0xFFEBCB8B),
                                                fontSize = 10.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f, fill = false)
                                            )
                                            Icon(
                                                Icons.Default.ArrowDropDown,
                                                contentDescription = "Asignar botón a $title",
                                                tint = Color(0xFF88C0D0),
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }

                                    DropdownMenu(
                                        expanded = isExpandedThis,
                                        onDismissRequest = { expandedActionDropdown = null },
                                        modifier = Modifier
                                            .background(Color(0xFF2E3440))
                                            .heightIn(max = 260.dp)
                                    ) {
                                        selectableButtons.forEach { (code, label) ->
                                            val isSelected = code == assignedCode
                                            DropdownMenuItem(
                                                text = {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.SpaceBetween,
                                                        modifier = Modifier.fillMaxWidth()
                                                    ) {
                                                        Text(
                                                            text = label,
                                                            color = if (isSelected) Color(0xFFEBCB8B) else Color(0xFFECEFF4),
                                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                                            fontSize = 11.5.sp
                                                        )
                                                        if (isSelected) {
                                                            Icon(
                                                                Icons.Default.Check,
                                                                contentDescription = null,
                                                                tint = Color(0xFFA3BE8C),
                                                                modifier = Modifier.size(14.dp)
                                                            )
                                                        }
                                                    }
                                                },
                                                onClick = {
                                                    expandedActionDropdown = null
                                                    onSetHotkeyAction(actionKey, code)
                                                }
                                            )
                                        }
                                    }
                                }

                                // Quick physical capture icon button
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = if (isCapturingThis) Color(0xFFBF616A) else Color(0xFF434C5E),
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clickable {
                                            capturingTarget = if (isCapturingThis) null else actionKey
                                        }
                                        .testTag("hotkey_action_capture_$actionKey")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = if (isCapturingThis) Icons.Default.Close else Icons.Default.Keyboard,
                                            contentDescription = "Capturar botón físico para $title",
                                            tint = Color.White,
                                            modifier = Modifier.size(15.dp)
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
}
