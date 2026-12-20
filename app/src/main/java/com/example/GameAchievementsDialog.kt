package com.example

import android.content.res.Configuration
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel

@Composable
fun GameAchievementsDialog(
    state: EmulatorState,
    onRefresh: () -> Unit,
    onDismiss: () -> Unit
) {
    val vm: GameBoyViewModel = viewModel()
    LaunchedEffect(state.retroAchievements.translateSpanish, state.raGameAchievements.size) {
        if (state.retroAchievements.translateSpanish &&
            state.raGameAchievements.any { it.titleEs.isBlank() && it.title.isNotBlank() }
        ) {
            vm.translateCurrentGameAchievementsIfNeeded()
        }
    }
    GameAchievementsModalContent(
        gameTitle = state.raGameTitle.ifBlank { state.currentGameTitle.ifBlank { "Logros del Juego" } },
        isHardcoreMode = state.raHardcoreMode,
        matchStatus = state.raMatchStatus,
        matchStatusDetail = state.raMatchStatusDetail,
        gameHash = state.raGameHash,
        unlockedCount = state.raUnlockedCount,
        totalCount = state.raTotalCount,
        achievements = state.raGameAchievements,
        isLoggedIn = state.raIsLoggedIn,
        isLoading = state.raMatchStatus == RaGameMatchStatus.LOADING,
        isGameLoaded = state.isGameLoaded,
        emulatorWarning = state.retroAchievements.emulatorWarning,
        isSpanishEnabled = state.retroAchievements.translateSpanish,
        isTranslating = state.retroAchievements.isTranslating,
        translationError = state.retroAchievements.translationError,
        onToggleSpanish = { vm.setRaTranslateSpanish(it) },
        onRetryTranslate = { vm.translateCurrentGameAchievementsIfNeeded(forceRetry = true) },
        onRefresh = onRefresh,
        onDismiss = onDismiss
    )
}

@Composable
fun GameAchievementsInspectionDialog(
    inspection: RaRomInspectionResult?,
    fallbackTitle: String,
    isHardcoreMode: Boolean,
    isLoading: Boolean,
    onRefresh: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val vm: GameBoyViewModel = viewModel()
    val vmState by vm.uiState.collectAsStateWithLifecycle()
    val showSpanish = vmState.retroAchievements.translateSpanish
    val resolvedTitle = inspection?.raGameTitle?.takeIf { it.isNotBlank() }
        ?: fallbackTitle.ifBlank { "Logros del Juego" }

    var translatedAchievements by remember(inspection) {
        mutableStateOf(
            RaTranslationManager.applyCachedTranslations(
                context,
                inspection?.achievements ?: emptyList()
            )
        )
    }
    var isTranslating by remember(inspection) { mutableStateOf(false) }
    var translationError by remember(inspection) { mutableStateOf<String?>(null) }
    var translateRetryTick by remember { mutableIntStateOf(0) }

    LaunchedEffect(inspection, showSpanish, isLoading, translateRetryTick) {
        val base = inspection?.achievements ?: emptyList()
        if (!showSpanish || isLoading || base.isEmpty()) {
            isTranslating = false
            return@LaunchedEffect
        }
        val withCache = RaTranslationManager.applyCachedTranslations(context, base)
        translatedAchievements = withCache
        if (withCache.none { it.titleEs.isBlank() && it.title.isNotBlank() }) {
            isTranslating = false
            translationError = null
            return@LaunchedEffect
        }
        isTranslating = true
        translationError = null
        val res = RaTranslationManager.translateAchievements(
            context = context,
            gameTitle = resolvedTitle,
            items = withCache,
            onBatchTranslated = { partial -> translatedAchievements = partial }
        )
        res.fold(
            onSuccess = { list ->
                translatedAchievements = list
                isTranslating = false
                translationError = null
            },
            onFailure = { err ->
                isTranslating = false
                translationError = err.localizedMessage ?: "No se pudieron traducir los logros."
            }
        )
    }

    val resolvedStatus = when {
        isLoading -> RaGameMatchStatus.LOADING
        inspection != null -> inspection.matchStatus
        else -> RaGameMatchStatus.IDLE
    }
    GameAchievementsModalContent(
        gameTitle = resolvedTitle,
        isHardcoreMode = isHardcoreMode,
        matchStatus = resolvedStatus,
        matchStatusDetail = inspection?.statusDetail,
        gameHash = inspection?.hash.orEmpty(),
        unlockedCount = inspection?.unlockedCount ?: 0,
        totalCount = inspection?.totalCount ?: 0,
        achievements = translatedAchievements,
        isLoggedIn = inspection?.isLoggedIn ?: false,
        isLoading = isLoading,
        isSpanishEnabled = showSpanish,
        isTranslating = isTranslating,
        translationError = translationError,
        onToggleSpanish = { enabled -> vm.setRaTranslateSpanish(enabled) },
        onRetryTranslate = { translateRetryTick++ },
        onRefresh = onRefresh,
        onDismiss = onDismiss
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GameAchievementsModalContent(
    gameTitle: String,
    isHardcoreMode: Boolean,
    matchStatus: RaGameMatchStatus,
    matchStatusDetail: String?,
    gameHash: String,
    unlockedCount: Int,
    totalCount: Int,
    achievements: List<RaGameAchievementItem>,
    isLoggedIn: Boolean,
    isLoading: Boolean,
    isGameLoaded: Boolean = true,
    emulatorWarning: String? = null,
    isSpanishEnabled: Boolean = true,
    isTranslating: Boolean = false,
    translationError: String? = null,
    onToggleSpanish: (Boolean) -> Unit = {},
    onRetryTranslate: () -> Unit = {},
    onRefresh: () -> Unit,
    onDismiss: () -> Unit
) {
    val config = LocalConfiguration.current
    val isLandscape = config.orientation == Configuration.ORIENTATION_LANDSCAPE ||
        config.screenWidthDp > config.screenHeightDp
    val maxHeight = (config.screenHeightDp * if (isLandscape) 0.92f else 0.90f).dp
    var filterMode by remember { mutableStateOf("TODOS") }

    val filteredAchievements = remember(achievements, filterMode) {
        when (filterMode) {
            "DESBLOQUEADOS" -> achievements.filter { it.unlocked }
            "PENDIENTES" -> achievements.filter { !it.unlocked }
            else -> achievements
        }
    }
    val totalPoints = remember(achievements) { achievements.sumOf { it.points } }
    val earnedPoints = remember(achievements) { achievements.filter { it.unlocked }.sumOf { it.points } }

    val headerSection: @Composable () -> Unit = {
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
                    imageVector = Icons.Default.EmojiEvents,
                    contentDescription = "Logros del juego",
                    tint = Color(0xFFEBCB8B),
                    modifier = Modifier.size(if (isLandscape) 20.dp else 22.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = gameTitle,
                        color = Color(0xFFECEFF4),
                        fontWeight = FontWeight.Bold,
                        fontSize = if (isLandscape) 13.5.sp else 14.5.sp,
                        maxLines = if (isLandscape) 2 else 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "RetroAchievements · ${if (isHardcoreMode) "Modo Hardcore" else "Modo Softcore"}",
                        color = Color(0xFF88C0D0),
                        fontSize = 10.5.sp
                    )
                }
            }
            IconButton(
                onClick = onRefresh,
                enabled = !isLoading,
                modifier = Modifier
                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    .testTag("game_achievements_refresh_btn")
            ) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = "Actualizar lista de logros",
                    tint = if (isLoading) Color(0xFF4C566A) else Color(0xFF88C0D0),
                    modifier = Modifier.size(19.dp)
                )
            }
        }
    }

    val controlsAndStatusSection: @Composable () -> Unit = {
        RaMatchStatusCard(
            status = matchStatus,
            matchStatusDetail = matchStatusDetail,
            gameHash = gameHash,
            unlockedCount = unlockedCount,
            totalCount = totalCount,
            earnedPoints = earnedPoints,
            totalPoints = totalPoints,
            isGameLoaded = isGameLoaded
        )

        if (!emulatorWarning.isNullOrBlank()) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = Color(0x22D08770),
                border = BorderStroke(1.dp, Color(0xFFD08770)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(9.dp),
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
                        text = emulatorWarning,
                        color = Color(0xFFECEFF4),
                        fontSize = 11.sp,
                        lineHeight = 15.sp
                    )
                }
            }
        }

        if (achievements.isNotEmpty()) {
            val achUnlockedCount = achievements.count { it.unlocked }
            val pendingCount = achievements.size - achUnlockedCount
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(
                    "TODOS" to "Todos (${achievements.size})",
                    "DESBLOQUEADOS" to "Ganados ($achUnlockedCount)",
                    "PENDIENTES" to "Pendientes ($pendingCount)"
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
                        modifier = Modifier
                            .height(28.dp)
                            .testTag("chip_game_ach_${key.lowercase()}")
                    )
                }
                FilterChip(
                    selected = isSpanishEnabled,
                    onClick = { onToggleSpanish(!isSpanishEnabled) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Translate,
                            contentDescription = "Idioma de los logros",
                            modifier = Modifier.size(13.dp)
                        )
                    },
                    label = {
                        Text(
                            text = if (isSpanishEnabled) "ES" else "EN",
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
                        .testTag("chip_game_ach_lang_es")
                )
            }

            if (isTranslating) {
                val translatedCount = achievements.count { it.titleEs.isNotBlank() }
                val progressText = if (translatedCount > 0 && achievements.isNotEmpty()) {
                    "Traduciendo logros al castellano ($translatedCount/${achievements.size})..."
                } else {
                    "Traduciendo logros al castellano..."
                }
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
                        text = progressText,
                        color = Color(0xFF88C0D0),
                        fontSize = 10.5.sp
                    )
                }
            } else if (isSpanishEnabled && !translationError.isNullOrBlank()) {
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
                            text = "No se pudo traducir: $translationError",
                            color = Color(0xFFECEFF4),
                            fontSize = 10.sp,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(
                            onClick = onRetryTranslate,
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
        }
    }

    val emptyListMessage = when {
        isLoading || matchStatus == RaGameMatchStatus.LOADING ->
            "Calculando hash MD5 de la ROM y consultando RetroAchievements..."
        achievements.isNotEmpty() && filterMode == "DESBLOQUEADOS" ->
            "Aún no has desbloqueado logros en este juego."
        achievements.isNotEmpty() && filterMode == "PENDIENTES" ->
            "¡Enhorabuena! Has desbloqueado todos los logros de este juego."
        matchStatus == RaGameMatchStatus.ACTIVE && !isLoggedIn ->
            "El hash es compatible con RetroAchievements. Inicia sesión con tu cuenta en Ajustes > 🏆 Logros para ver la lista completa de logros y tu progreso."
        matchStatus == RaGameMatchStatus.HASH_MISMATCH ->
            matchStatusDetail?.takeIf { it.isNotBlank() }
                ?: "La ROM no coincide con ningún hash oficial de RetroAchievements."
        else ->
            matchStatusDetail?.takeIf { it.isNotBlank() }
                ?: "No hay logros disponibles para mostrar en este momento."
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = Color(0xFF2E3440),
            border = BorderStroke(1.5.dp, Color(0xFF4C566A)),
            shadowElevation = 12.dp,
            modifier = Modifier
                .padding(horizontal = 12.dp, vertical = 8.dp)
                .fillMaxWidth(if (isLandscape) 0.94f else 0.94f)
                .widthIn(max = if (isLandscape) 880.dp else 680.dp)
                .heightIn(max = maxHeight)
                .testTag("game_achievements_dialog")
        ) {
            if (isLandscape) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(maxHeight)
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Left column: game title, hash/progress summary, filters, translation status, and Close button
                    Column(
                        modifier = Modifier
                            .weight(0.42f)
                            .fillMaxHeight(),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            headerSection()
                            controlsAndStatusSection()
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        HorizontalDivider(color = Color(0xFF3B4252), thickness = 1.dp)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            TextButton(
                                onClick = onDismiss,
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("game_achievements_close_btn")
                            ) {
                                Text("Cerrar", color = Color(0xFF88C0D0), fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    // Subtle vertical divider between columns
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .fillMaxHeight()
                            .background(Color(0xFF3B4252))
                    )

                    // Right column: full-height scrollable list of achievements
                    Box(
                        modifier = Modifier
                            .weight(0.58f)
                            .fillMaxHeight(),
                        contentAlignment = if (filteredAchievements.isEmpty()) Alignment.Center else Alignment.TopStart
                    ) {
                        if (filteredAchievements.isEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Color(0xFF1E222A),
                                border = BorderStroke(1.dp, Color(0xFF3B4252)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = emptyListMessage,
                                    color = Color(0xFFD8DEE9),
                                    fontSize = 12.sp,
                                    modifier = Modifier.padding(14.dp)
                                )
                            }
                        } else {
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .fillMaxHeight(),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                contentPadding = PaddingValues(vertical = 2.dp)
                            ) {
                                items(filteredAchievements, key = { it.id }) { ach ->
                                    RaGameAchievementRow(ach = ach, showSpanish = isSpanishEnabled)
                                }
                            }
                        }
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    headerSection()
                    controlsAndStatusSection()

                    if (filteredAchievements.isEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Color(0xFF1E222A),
                            border = BorderStroke(1.dp, Color(0xFF3B4252)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = emptyListMessage,
                                color = Color(0xFFD8DEE9),
                                fontSize = 12.sp,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f, fill = false)
                                .heightIn(min = 120.dp, max = 380.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            contentPadding = PaddingValues(vertical = 2.dp)
                        ) {
                            items(filteredAchievements, key = { it.id }) { ach ->
                                RaGameAchievementRow(ach = ach, showSpanish = isSpanishEnabled)
                            }
                        }
                    }

                    HorizontalDivider(color = Color(0xFF3B4252), thickness = 1.dp)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("game_achievements_close_btn")
                        ) {
                            Text("Cerrar", color = Color(0xFF88C0D0), fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun RaMatchStatusCard(
    state: EmulatorState,
    earnedPoints: Int = 0,
    totalPoints: Int = 0
) {
    RaMatchStatusCard(
        status = state.raMatchStatus,
        matchStatusDetail = state.raMatchStatusDetail,
        gameHash = state.raGameHash,
        unlockedCount = state.raUnlockedCount,
        totalCount = state.raTotalCount,
        earnedPoints = earnedPoints,
        totalPoints = totalPoints,
        isGameLoaded = state.isGameLoaded
    )
}

@Composable
fun RaMatchStatusCard(
    status: RaGameMatchStatus,
    matchStatusDetail: String?,
    gameHash: String,
    unlockedCount: Int,
    totalCount: Int,
    earnedPoints: Int = 0,
    totalPoints: Int = 0,
    isGameLoaded: Boolean = true
) {
    val (accentColor, badgeText, summaryText) = when (status) {
        RaGameMatchStatus.ACTIVE -> Triple(
            Color(0xFFA3BE8C),
            "ACTIVO · HASH VERIFICADO",
            if (totalCount > 0) {
                "$unlockedCount/$totalCount logros" +
                    if (totalPoints > 0) " · $earnedPoints/$totalPoints pts" else ""
            } else {
                matchStatusDetail?.takeIf { it.isNotBlank() } ?: "Hash compatible con RetroAchievements."
            }
        )
        RaGameMatchStatus.LOADING -> Triple(
            Color(0xFF88C0D0),
            "VERIFICANDO HASH...",
            matchStatusDetail?.takeIf { it.isNotBlank() } ?: "Consultando RetroAchievements..."
        )
        RaGameMatchStatus.HASH_MISMATCH -> Triple(
            Color(0xFFD08770),
            "HASH NO COINCIDE",
            matchStatusDetail?.takeIf { it.isNotBlank() } ?: "Esta ROM no coincide con ningún hash oficial de RetroAchievements."
        )
        RaGameMatchStatus.NO_ACHIEVEMENTS -> Triple(
            Color(0xFFEBCB8B),
            "SIN SET DE LOGROS",
            matchStatusDetail?.takeIf { it.isNotBlank() } ?: "El juego fue reconocido pero no tiene logros publicados."
        )
        RaGameMatchStatus.UNSUPPORTED_SYSTEM -> Triple(
            Color(0xFF81A1C1),
            "SISTEMA SIN SOPORTE",
            matchStatusDetail?.takeIf { it.isNotBlank() } ?: "Esta consola no está soportada por RetroAchievements."
        )
        RaGameMatchStatus.DISABLED -> Triple(
            Color(0xFF6B778D),
            "DESACTIVADO / SIN SESIÓN",
            matchStatusDetail?.takeIf { it.isNotBlank() } ?: "Activa RetroAchievements e inicia sesión en Ajustes > 🏆 Logros."
        )
        RaGameMatchStatus.ERROR -> Triple(
            Color(0xFFBF616A),
            "ERROR DE VERIFICACIÓN",
            matchStatusDetail?.takeIf { it.isNotBlank() } ?: "No se pudo verificar el juego en RetroAchievements."
        )
        RaGameMatchStatus.IDLE -> if (!isGameLoaded) {
            Triple(
                Color(0xFF6B778D),
                "SIN JUEGO EN EJECUCIÓN",
                "Abre un juego para verificar su hash y los logros activos en tiempo real."
            )
        } else {
            Triple(
                Color(0xFF6B778D),
                "PENDIENTE DE VERIFICAR",
                "Pulsa actualizar o reinicia el juego para verificar logros."
            )
        }
    }

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = Color(0xFF1E222A),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.75f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = when (status) {
                            RaGameMatchStatus.HASH_MISMATCH,
                            RaGameMatchStatus.ERROR -> Icons.Default.Warning
                            RaGameMatchStatus.ACTIVE -> Icons.Default.CheckCircle
                            else -> Icons.Default.EmojiEvents
                        },
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = badgeText,
                        color = accentColor,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
                if (gameHash.isNotBlank()) {
                    Text(
                        text = "MD5: ${gameHash.take(10)}…",
                        color = Color(0xFF88C0D0),
                        fontSize = 9.5.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }
            Text(
                text = summaryText,
                color = Color(0xFFD8DEE9),
                fontSize = 11.5.sp,
                lineHeight = 15.sp
            )
            if (status == RaGameMatchStatus.ACTIVE && totalCount > 0) {
                val pct = (unlockedCount.toFloat() / totalCount.toFloat()).coerceIn(0f, 1f)
                LinearProgressIndicator(
                    progress = { pct },
                    color = Color(0xFFEBCB8B),
                    trackColor = Color(0xFF2E3440),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(RoundedCornerShape(3.dp))
                )
            }
        }
    }
}

@Composable
fun RaGameAchievementRow(
    ach: RaGameAchievementItem,
    showSpanish: Boolean = true
) {
    val displayTitle = if (showSpanish && ach.titleEs.isNotBlank()) ach.titleEs else ach.title
    val displayDesc = if (showSpanish && ach.descriptionEs.isNotBlank()) ach.descriptionEs else ach.description
    val accent = when {
        ach.unlockedHardcore -> Color(0xFFEBCB8B)
        ach.unlocked -> Color(0xFFA3BE8C)
        else -> Color(0xFF6B778D)
    }
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = if (ach.unlocked) Color(0xFF232936) else Color(0xFF1E222A),
        border = BorderStroke(1.dp, if (ach.unlocked) accent.copy(alpha = 0.65f) else Color(0xFF3B4252)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .background(accent.copy(alpha = 0.16f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (ach.unlocked) Icons.Default.EmojiEvents else Icons.Default.Lock,
                    contentDescription = if (ach.unlocked) "Desbloqueado" else "Bloqueado",
                    tint = accent,
                    modifier = Modifier.size(18.dp)
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = displayTitle,
                        color = if (ach.unlocked) Color(0xFFECEFF4) else Color(0xFFD8DEE9),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f, fill = false),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Surface(
                        shape = RoundedCornerShape(5.dp),
                        color = accent.copy(alpha = 0.20f)
                    ) {
                        Text(
                            text = "${ach.points} pts",
                            color = accent,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                        )
                    }
                }
                if (displayDesc.isNotBlank()) {
                    Text(
                        text = displayDesc,
                        color = Color(0xFFB8C0CE),
                        fontSize = 10.5.sp,
                        lineHeight = 14.sp
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val stateLabel = when {
                        ach.unlockedHardcore -> "✓ Desbloqueado (Hardcore)"
                        ach.unlocked -> "✓ Desbloqueado (Softcore)"
                        else -> "Bloqueado"
                    }
                    Text(
                        text = stateLabel,
                        color = accent,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    if (!ach.unlocked && ach.measuredProgress.isNotBlank()) {
                        Text(
                            text = "• Progreso: ${ach.measuredProgress}",
                            color = Color(0xFF88C0D0),
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }
    }
}
