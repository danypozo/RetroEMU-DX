package com.example

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Gamepad
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel

@Composable
fun RetroAchievementsSettingsSection(
    state: EmulatorState,
    activeSubTab: Int = 0,
    onSetRaEnabled: (Boolean) -> Unit,
    onSetRaHardcoreMode: (Boolean) -> Unit,
    onLoginRa: (String, String) -> Unit,
    onLogoutRa: () -> Unit,
    onRefreshCurrentGameAchievements: () -> Unit = {},
    onClearRaUnlockedHistory: () -> Unit = {}
) {
    if (activeSubTab == 1) {
        RetroAchievementsHistoryAndGameSubTab(
            state = state,
            onRefreshCurrentGameAchievements = onRefreshCurrentGameAchievements,
            onClearRaUnlockedHistory = onClearRaUnlockedHistory
        )
        return
    }

    val vm: GameBoyViewModel = viewModel()
    var usernameInput by remember(state.raUsername) { mutableStateOf(state.raUsername) }
    var passwordInput by remember(state.raPassword) { mutableStateOf(state.raPassword) }
    var passwordVisible by remember { mutableStateOf(false) }

    // 1. HEADER & ACCOUNT STATUS CARD
    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFF282C37)),
        shape = RoundedCornerShape(10.dp)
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
                    modifier = Modifier.weight(1f, fill = false)
                ) {
                    Icon(
                        imageVector = Icons.Default.EmojiEvents,
                        contentDescription = "RetroAchievements",
                        tint = Color(0xFFEBCB8B),
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "RetroAchievements",
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFECEFF4),
                            fontSize = 14.sp
                        )
                        Text(
                            text = "Motor nativo rcheevos v12.5.0 (retroachievements.org)",
                            color = Color(0xFF88C0D0),
                            fontSize = 10.sp
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (state.raIsLoggedIn) Color(0x33A3BE8C) else Color(0x334C566A),
                    border = BorderStroke(
                        1.dp,
                        if (state.raIsLoggedIn) Color(0xFFA3BE8C) else Color(0xFF4C566A)
                    )
                ) {
                    Text(
                        text = if (state.raIsLoggedIn) "Conectado" else "Sin sesión",
                        color = if (state.raIsLoggedIn) Color(0xFFA3BE8C) else Color(0xFFD8DEE9),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            if (state.raIsLoggedIn) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color(0xFF1E222A),
                    border = BorderStroke(1.dp, Color(0xFF3B4252)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = "Cuenta verificada",
                                    tint = Color(0xFFA3BE8C),
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = state.raUsername,
                                    color = Color(0xFFECEFF4),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                )
                            }
                            Text(
                                text = "HC: ${state.raUserScore} pts  |  SC: ${state.raSoftcoreScore} pts",
                                color = Color(0xFFEBCB8B),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        if (state.isGameLoaded) {
                            HorizontalDivider(color = Color(0xFF2E3440), thickness = 1.dp)
                            val activeLabel = when (state.raMatchStatus) {
                                RaGameMatchStatus.ACTIVE ->
                                    "Juego activo: ${state.raGameTitle.ifBlank { state.currentGameTitle }} (${state.raUnlockedCount}/${state.raTotalCount} logros)"
                                RaGameMatchStatus.HASH_MISMATCH ->
                                    "⚠️ Hash de «${state.currentGameTitle.ifBlank { "ROM" }}» no coincide con RetroAchievements"
                                RaGameMatchStatus.NO_ACHIEVEMENTS ->
                                    "Juego reconocido sin logros publicados (${state.raGameTitle})"
                                else -> state.raMatchStatusDetail ?: "Juego en curso: ${state.currentGameTitle}"
                            }
                            Text(
                                text = activeLabel,
                                color = if (state.raMatchStatus == RaGameMatchStatus.HASH_MISMATCH) Color(0xFFD08770) else Color(0xFF88C0D0),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }

            val raStatusMsg = state.raStatusMessage
            if (!raStatusMsg.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color(0xFF1E222A),
                    border = BorderStroke(1.dp, Color(0xFF4C566A)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = raStatusMsg,
                        color = Color(0xFFD8DEE9),
                        fontSize = 11.sp,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                    )
                }
            }
        }
    }

    // 2. SWITCHES: ENABLE + HARDCORE MODE
    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFF282C37)),
        shape = RoundedCornerShape(10.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    Text(
                        text = "Activar RetroAchievements",
                        color = Color(0xFFECEFF4),
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                    Text(
                        text = "Identifica automáticamente tus ROMs y desbloquea logros en vivo al jugar.",
                        color = Color(0xFFD8DEE9),
                        fontSize = 10.sp
                    )
                }
                Switch(
                    checked = state.raEnabled,
                    onCheckedChange = onSetRaEnabled,
                    modifier = Modifier.testTag("ra_enabled_switch"),
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color(0xFF1E222A),
                        checkedTrackColor = Color(0xFFA3BE8C),
                        uncheckedThumbColor = Color(0xFFD8DEE9),
                        uncheckedTrackColor = Color(0xFF3B4252)
                    )
                )
            }

            HorizontalDivider(color = Color(0xFF3B4252), thickness = 1.dp)

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    Text(
                        text = "Modo Hardcore (Oficial)",
                        color = Color(0xFFEBCB8B),
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                    Text(
                        text = "Desactiva Rebobinado, Trucos y carga de Savestates para obtener puntuación Hardcore.",
                        color = Color(0xFFD8DEE9),
                        fontSize = 10.sp
                    )
                }
                Switch(
                    checked = state.raHardcoreMode,
                    onCheckedChange = onSetRaHardcoreMode,
                    enabled = state.raEnabled,
                    modifier = Modifier.testTag("ra_hardcore_switch"),
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color(0xFF1E222A),
                        checkedTrackColor = Color(0xFFEBCB8B),
                        uncheckedThumbColor = Color(0xFFD8DEE9),
                        uncheckedTrackColor = Color(0xFF3B4252)
                    )
                )
            }

            val hcWarn = state.retroAchievements.emulatorWarning
            if (state.raEnabled && (state.raHardcoreMode || !hcWarn.isNullOrBlank())) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (!hcWarn.isNullOrBlank()) Color(0x26D08770) else Color(0xFF1E222A),
                    border = BorderStroke(
                        1.dp,
                        if (!hcWarn.isNullOrBlank()) Color(0xFFD08770) else Color(0xFF4C566A)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Warning,
                                contentDescription = null,
                                tint = Color(0xFFD08770),
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = hcWarn?.takeIf { it.isNotBlank() }
                                    ?: "Aviso del servidor: RetroAchievements solo habilita desbloqueos Hardcore en emuladores registrados oficialmente en retroachievements.org. Si ves «Warning: Unknown Emulator», usa modo Softcore para que tus logros se guarden.",
                                color = Color(0xFFECEFF4),
                                fontSize = 10.5.sp,
                                lineHeight = 14.5.sp
                            )
                        }
                        if (state.raHardcoreMode) {
                            OutlinedButton(
                                onClick = { onSetRaHardcoreMode(false) },
                                border = BorderStroke(1.dp, Color(0xFFA3BE8C)),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFA3BE8C)),
                                shape = RoundedCornerShape(6.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 40.dp)
                                    .testTag("ra_switch_softcore_btn")
                            ) {
                                Text(
                                    text = "Cambiar a Softcore (Recomendado)",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
            HorizontalDivider(color = Color(0xFF3B4252), thickness = 1.dp)

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    Text(
                        text = "Traducir logros al castellano (IA)",
                        color = Color(0xFF88C0D0),
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                    Text(
                        text = "Traduce automáticamente los títulos y descripciones al español con caché local en el dispositivo.",
                        color = Color(0xFFD8DEE9),
                        fontSize = 10.sp
                    )
                }
                Switch(
                    checked = state.retroAchievements.translateSpanish,
                    onCheckedChange = { vm.setRaTranslateSpanish(it) },
                    modifier = Modifier.testTag("ra_translate_es_switch"),
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color(0xFF1E222A),
                        checkedTrackColor = Color(0xFF88C0D0),
                        uncheckedThumbColor = Color(0xFFD8DEE9),
                        uncheckedTrackColor = Color(0xFF3B4252)
                    )
                )
            }
        }
    }

    // 3. CREDENTIALS LOGIN CARD
    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFF282C37)),
        shape = RoundedCornerShape(10.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Cuenta de RetroAchievements",
                color = Color(0xFF88C0D0),
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp
            )

            val fieldColors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = Color(0xFFECEFF4),
                unfocusedTextColor = Color(0xFFECEFF4),
                focusedBorderColor = Color(0xFF88C0D0),
                unfocusedBorderColor = Color(0xFF4C566A),
                focusedLabelColor = Color(0xFF88C0D0),
                unfocusedLabelColor = Color(0xFFD8DEE9),
                cursorColor = Color(0xFF88C0D0)
            )

            OutlinedTextField(
                value = usernameInput,
                onValueChange = { usernameInput = it },
                label = { Text("Usuario de RetroAchievements", fontSize = 12.sp) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Person,
                        contentDescription = null,
                        tint = Color(0xFF88C0D0)
                    )
                },
                singleLine = true,
                colors = fieldColors,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("ra_username_input")
            )

            OutlinedTextField(
                value = passwordInput,
                onValueChange = { passwordInput = it },
                label = { Text("Contraseña", fontSize = 12.sp) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = null,
                        tint = Color(0xFF88C0D0)
                    )
                },
                trailingIcon = {
                    IconButton(
                        onClick = { passwordVisible = !passwordVisible },
                        modifier = Modifier
                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            .testTag("ra_password_visibility_toggle")
                    ) {
                        Icon(
                            imageVector = if (passwordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                            contentDescription = if (passwordVisible) "Ocultar contraseña" else "Mostrar contraseña",
                            tint = Color(0xFFD8DEE9)
                        )
                    }
                },
                singleLine = true,
                visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                colors = fieldColors,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("ra_password_input")
            )

            Text(
                text = "Se inicia sesión directamente contra retroachievements.org (HTTPS). Tus datos de sesión se guardan automáticamente en retroachievements.json dentro de tu Carpeta de Usuario para restaurarse si reinstalas la app.",
                color = Color(0xFFA3BE8C),
                fontSize = 10.sp
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = { onLoginRa(usernameInput.trim(), passwordInput) },
                    enabled = !state.raIsLoggingIn && usernameInput.isNotBlank() && passwordInput.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF88C0D0),
                        contentColor = Color(0xFF1E222A)
                    ),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("ra_login_button")
                ) {
                    if (state.raIsLoggingIn) {
                        CircularProgressIndicator(
                            color = Color(0xFF1E222A),
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Conectando...", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    } else {
                        Text(
                            text = if (state.raIsLoggedIn) "Actualizar sesión" else "Iniciar sesión",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                if (state.raIsLoggedIn || state.raUsername.isNotBlank()) {
                    OutlinedButton(
                        onClick = {
                            passwordInput = ""
                            onLogoutRa()
                        },
                        enabled = !state.raIsLoggingIn,
                        border = BorderStroke(1.dp, Color(0xFFBF616A)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFBF616A)),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("ra_logout_button")
                    ) {
                        Text("Cerrar sesión", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    // 4. COMPATIBILITY INFO CARD
    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFF282C37)),
        shape = RoundedCornerShape(10.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Info,
                    contentDescription = null,
                    tint = Color(0xFF88C0D0),
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Compatibilidad de núcleos",
                    color = Color(0xFFECEFF4),
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp
                )
            }
            Text(
                text = "Compatible con los sistemas retro cuyos núcleos Libretro exponen mapas de memoria estándar (NES, SNES, GB/GBC/GBA, Mega Drive/Sega CD/32X, Master System, Game Gear, PC Engine/CD, PSX, N64, PSP, Arcade/Neo Geo/CPS, NDS, Saturn, Dreamcast, Atari). Los archivos ROM deben coincidir con los hashes oficiales de RetroAchievements.",
                color = Color(0xFFD8DEE9),
                fontSize = 10.sp
            )
            Spacer(modifier = Modifier.height(2.dp))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RetroAchievementsHistoryAndGameSubTab(
    state: EmulatorState,
    onRefreshCurrentGameAchievements: () -> Unit,
    onClearRaUnlockedHistory: () -> Unit
) {
    val vm: GameBoyViewModel = viewModel()
    val context = LocalContext.current
    var filterMode by remember { mutableStateOf("TODOS") }
    var showClearConfirm by remember { mutableStateOf(false) }
    var historyCacheRevision by remember { mutableIntStateOf(0) }
    val showSpanish = state.retroAchievements.translateSpanish

    LaunchedEffect(state.isGameLoaded, state.raGameId) {
        if (state.isGameLoaded) {
            onRefreshCurrentGameAchievements()
        }
    }

    LaunchedEffect(showSpanish, state.raGameAchievements.size) {
        if (showSpanish && state.raGameAchievements.any { it.titleEs.isBlank() && it.title.isNotBlank() }) {
            vm.translateCurrentGameAchievementsIfNeeded()
        }
    }

    LaunchedEffect(showSpanish, state.raUnlockedHistory) {
        if (!showSpanish || state.raUnlockedHistory.isEmpty()) return@LaunchedEffect
        val uncached = state.raUnlockedHistory.mapIndexedNotNull { idx, entry ->
            if (entry.achievementTitleEs.isBlank() &&
                entry.achievementTitle.isNotBlank() &&
                RaTranslationManager.getCachedForAchievement(
                    context,
                    0,
                    entry.achievementTitle,
                    entry.achievementDescription
                ) == null
            ) {
                RaGameAchievementItem(
                    id = -(idx + 1),
                    title = entry.achievementTitle,
                    description = entry.achievementDescription,
                    points = entry.points,
                    unlocked = true,
                    unlockedHardcore = entry.isHardcore
                )
            } else null
        }.distinctBy { it.title to it.description }
        if (uncached.isNotEmpty()) {
            RaTranslationManager.translateAchievements(context, "", uncached)
            historyCacheRevision++
        }
    }

    val currentAchievements = state.raGameAchievements
    val totalPoints = remember(currentAchievements) { currentAchievements.sumOf { it.points } }
    val earnedPoints = remember(currentAchievements) { currentAchievements.filter { it.unlocked }.sumOf { it.points } }
    val filteredAchievements = remember(currentAchievements, filterMode) {
        when (filterMode) {
            "DESBLOQUEADOS" -> currentAchievements.filter { it.unlocked }
            "PENDIENTES" -> currentAchievements.filter { !it.unlocked }
            else -> currentAchievements
        }
    }

    // 1. CURRENT GAME ACHIEVEMENTS CARD
    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFF282C37)),
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier.testTag("ra_current_game_card")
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
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.Gamepad,
                        contentDescription = null,
                        tint = Color(0xFF88C0D0),
                        modifier = Modifier.size(19.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Column {
                        Text(
                            text = "Logros del Juego Actual",
                            color = Color(0xFFECEFF4),
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.5.sp
                        )
                        if (state.isGameLoaded) {
                            Text(
                                text = state.raGameTitle.ifBlank { state.currentGameTitle },
                                color = Color(0xFFEBCB8B),
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                if (state.isGameLoaded) {
                    IconButton(
                        onClick = onRefreshCurrentGameAchievements,
                        modifier = Modifier
                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            .testTag("ra_subtab_refresh_game_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Actualizar logros del juego",
                            tint = Color(0xFF88C0D0),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            RaMatchStatusCard(
                state = state,
                earnedPoints = earnedPoints,
                totalPoints = totalPoints
            )

            val subtabWarning = state.retroAchievements.emulatorWarning
            if (!subtabWarning.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color(0x26D08770),
                    border = BorderStroke(1.dp, Color(0xFFD08770)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Warning,
                            contentDescription = null,
                            tint = Color(0xFFD08770),
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = subtabWarning,
                            color = Color(0xFFECEFF4),
                            fontSize = 10.5.sp,
                            lineHeight = 14.5.sp
                        )
                    }
                }
            }

            if (currentAchievements.isNotEmpty()) {
                val unlockedCnt = currentAchievements.count { it.unlocked }
                val pendingCnt = currentAchievements.size - unlockedCnt
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        "TODOS" to "Todos (${currentAchievements.size})",
                        "DESBLOQUEADOS" to "Ganados ($unlockedCnt)",
                        "PENDIENTES" to "Pendientes ($pendingCnt)"
                    ).forEach { (key, label) ->
                        val selected = filterMode == key
                        FilterChip(
                            selected = selected,
                            onClick = { filterMode = key },
                            label = {
                                Text(
                                    text = label,
                                    fontSize = 10.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = Color(0xFF5E81AC),
                                selectedLabelColor = Color.White,
                                containerColor = Color(0xFF1E222A),
                                labelColor = Color(0xFFD8DEE9)
                            ),
                            modifier = Modifier.height(28.dp)
                        )
                    }
                    FilterChip(
                        selected = showSpanish,
                        onClick = { vm.setRaTranslateSpanish(!showSpanish) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Translate,
                                contentDescription = "Idioma de los logros",
                                modifier = Modifier.size(13.dp)
                            )
                        },
                        label = {
                            Text(
                                text = if (showSpanish) "ES" else "EN",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Color(0xFF3B6B52),
                            selectedLabelColor = Color(0xFFECEFF4),
                            selectedLeadingIconColor = Color(0xFFA3BE8C),
                            containerColor = Color(0xFF1E222A),
                            labelColor = Color(0xFFD8DEE9),
                            iconColor = Color(0xFF88C0D0)
                        ),
                        modifier = Modifier
                            .height(28.dp)
                            .testTag("ra_subtab_translate_chip")
                    )
                }

                if (state.retroAchievements.isTranslating) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        CircularProgressIndicator(
                            color = Color(0xFF88C0D0),
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = "Traduciendo logros al castellano...",
                            color = Color(0xFF88C0D0),
                            fontSize = 10.5.sp
                        )
                    }
                } else if (showSpanish && !state.retroAchievements.translationError.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Color(0x22BF616A),
                        border = BorderStroke(1.dp, Color(0xFFBF616A)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 9.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "No se pudo traducir: ${state.retroAchievements.translationError}",
                                color = Color(0xFFECEFF4),
                                fontSize = 10.sp,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(
                                onClick = { vm.translateCurrentGameAchievementsIfNeeded(forceRetry = true) },
                                modifier = Modifier.defaultMinSize(minHeight = 36.dp)
                            ) {
                                Text(
                                    text = "Reintentar",
                                    color = Color(0xFF88C0D0),
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    filteredAchievements.forEach { ach ->
                        RaGameAchievementRow(ach = ach, showSpanish = showSpanish)
                    }
                }
            }
        }
    }

    // 2. EARNED ACHIEVEMENTS HISTORY LOG CARD
    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFF282C37)),
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier.testTag("ra_history_log_card")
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
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.History,
                        contentDescription = null,
                        tint = Color(0xFFEBCB8B),
                        modifier = Modifier.size(19.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Column {
                        Text(
                            text = "Historial de Logros Ganados",
                            color = Color(0xFFECEFF4),
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.5.sp
                        )
                        Text(
                            text = "${state.raUnlockedHistory.size} logros registrados (Juego · Día · Logro)",
                            color = Color(0xFFA3BE8C),
                            fontSize = 10.sp
                        )
                    }
                }

                if (state.raUnlockedHistory.isNotEmpty()) {
                    OutlinedButton(
                        onClick = { showClearConfirm = true },
                        border = BorderStroke(1.dp, Color(0xFFBF616A)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFBF616A)),
                        shape = RoundedCornerShape(6.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 40.dp)
                            .testTag("ra_clear_history_btn")
                    ) {
                        Icon(Icons.Default.DeleteSweep, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Limpiar", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            if (state.raUnlockedHistory.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color(0xFF1E222A),
                    border = BorderStroke(1.dp, Color(0xFF3B4252)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Aún no has ganado logros registrados en esta sesión o en Carpeta de Usuario. Al desbloquear un logro verás aquí el juego, el día y el detalle del logro.",
                        color = Color(0xFFD8DEE9),
                        fontSize = 11.sp,
                        lineHeight = 15.sp,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    state.raUnlockedHistory.forEach { entry ->
                        val cachedTx = remember(
                            entry.achievementTitle,
                            entry.achievementDescription,
                            showSpanish,
                            historyCacheRevision
                        ) {
                            if (showSpanish && entry.achievementTitleEs.isBlank()) {
                                RaTranslationManager.getCachedForAchievement(
                                    context,
                                    0,
                                    entry.achievementTitle,
                                    entry.achievementDescription
                                )
                            } else null
                        }
                        val displayTitle = if (showSpanish) {
                            entry.achievementTitleEs.ifBlank { cachedTx?.titleEs.orEmpty() }
                                .ifBlank { entry.achievementTitle }
                        } else {
                            entry.achievementTitle
                        }
                        val displayDescription = if (showSpanish) {
                            entry.achievementDescriptionEs.ifBlank { cachedTx?.descriptionEs.orEmpty() }
                                .ifBlank { entry.achievementDescription }
                        } else {
                            entry.achievementDescription
                        }
                        val accent = if (entry.isHardcore) Color(0xFFEBCB8B) else Color(0xFFA3BE8C)
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color(0xFF1E222A),
                            border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = entry.gameTitle + if (entry.systemTag.isNotBlank()) " (${entry.systemTag})" else "",
                                        color = Color(0xFF88C0D0),
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = entry.formattedDateTime.ifBlank { "-" },
                                        color = Color(0xFFD8DEE9),
                                        fontSize = 9.5.sp
                                    )
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.EmojiEvents,
                                        contentDescription = null,
                                        tint = accent,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = displayTitle,
                                        color = Color(0xFFECEFF4),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(5.dp),
                                        color = accent.copy(alpha = 0.2f)
                                    ) {
                                        Text(
                                            text = "+${entry.points} pts · ${if (entry.isHardcore) "HC" else "SC"}",
                                            color = accent,
                                            fontSize = 9.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                        )
                                    }
                                }
                                if (displayDescription.isNotBlank()) {
                                    Text(
                                        text = displayDescription,
                                        color = Color(0xFFB8C0CE),
                                        fontSize = 10.5.sp,
                                        lineHeight = 14.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            containerColor = Color(0xFF2E3440),
            title = {
                Text(
                    text = "¿Limpiar historial de logros?",
                    color = Color(0xFFECEFF4),
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )
            },
            text = {
                Text(
                    text = "Se eliminará el registro local de logros ganados (tu cuenta en retroachievements.org no se verá afectada).",
                    color = Color(0xFFD8DEE9),
                    fontSize = 12.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showClearConfirm = false
                        onClearRaUnlockedHistory()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFBF616A))
                ) {
                    Text("Limpiar", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) {
                    Text("Cancelar", color = Color(0xFF88C0D0))
                }
            }
        )
    }
}
