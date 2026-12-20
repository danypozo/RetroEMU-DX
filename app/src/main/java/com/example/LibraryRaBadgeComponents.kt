package com.example

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.delay

@Composable
fun RomRaBadgePill(
    rom: RomItem,
    systemTag: String,
    compact: Boolean = true,
    debounceMs: Long = 220L,
    onOpenAchievements: ((RomItem, String) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val consoleId = remember(systemTag) { RetroAchievementsManager.consoleIdForSystemTag(systemTag) }
    if (consoleId <= 0) return

    val vm: GameBoyViewModel = viewModel()
    val uiState by vm.uiState.collectAsStateWithLifecycle()
    val raState = uiState.retroAchievements
    val romKey = remember(rom.fileName, rom.sizeBytes, systemTag) {
        RaRomCacheManager.buildRomKey(rom, systemTag)
    }
    val summary = raState.romBadgeCache[romKey]
    val isInspecting = romKey in raState.inspectingRomKeys
    val extLower = remember(rom.extension, rom.fileName) {
        rom.extension.lowercase().ifBlank { rom.fileName.substringAfterLast('.', "").lowercase() }
    }
    val isCompressedDisc = extLower in setOf("chd", "rvz", "gcz", "wbfs", "wia", "ciso")

    // Lazy automatic background verification as cards become visible / focused
    LaunchedEffect(romKey, raState.isLoggedIn, raState.enabled) {
        if (!isCompressedDisc) {
            val needsLoggedInUpgrade = raState.isLoggedIn &&
                summary != null &&
                summary.matchStatus == RaGameMatchStatus.ACTIVE &&
                summary.totalCount == 0 &&
                !summary.isLoggedIn
            if (summary == null || summary.matchStatus == RaGameMatchStatus.ERROR || needsLoggedInUpgrade) {
                delay(debounceMs)
                vm.requestBackgroundRaBadgeInspection(rom, systemTag)
            }
        }
    }

    val accentColor = when {
        isInspecting -> Color(0xFF88C0D0)
        summary?.matchStatus == RaGameMatchStatus.ACTIVE -> Color(0xFFEBCB8B)
        summary?.matchStatus == RaGameMatchStatus.NO_ACHIEVEMENTS -> Color(0xFF81A1C1)
        summary?.matchStatus == RaGameMatchStatus.HASH_MISMATCH -> Color(0xFFD08770)
        summary == null && isCompressedDisc -> Color(0xFF88C0D0)
        else -> Color(0xFF88C0D0)
    }

    val label = when {
        isInspecting -> if (compact) "RA..." else "Comprobando RA..."
        summary?.matchStatus == RaGameMatchStatus.ACTIVE && summary.totalCount > 0 -> {
            if (compact) "${summary.unlockedCount}/${summary.totalCount}"
            else "${summary.unlockedCount}/${summary.totalCount} logros"
        }
        summary?.matchStatus == RaGameMatchStatus.ACTIVE -> {
            if (compact) "Logros ✓" else "Hash compatible ✓"
        }
        summary?.matchStatus == RaGameMatchStatus.NO_ACHIEVEMENTS -> {
            if (compact) "0 logros" else "Sin logros"
        }
        summary?.matchStatus == RaGameMatchStatus.HASH_MISMATCH -> {
            if (compact) "Hash ✗" else "Hash incompatible"
        }
        summary == null && isCompressedDisc -> {
            if (compact) "RA" else "RA (al iniciar)"
        }
        else -> if (compact) "RA" else "Ver logros"
    }

    val bgAlpha = if (summary?.matchStatus == RaGameMatchStatus.ACTIVE) 0.22f else 0.14f
    val borderAlpha = if (summary?.matchStatus == RaGameMatchStatus.ACTIVE) 0.78f else 0.45f

    Surface(
        onClick = { onOpenAchievements?.invoke(rom, systemTag) },
        enabled = onOpenAchievements != null,
        shape = RoundedCornerShape(6.dp),
        color = accentColor.copy(alpha = bgAlpha),
        border = BorderStroke(0.9.dp, accentColor.copy(alpha = borderAlpha)),
        modifier = modifier.testTag("rom_ra_badge_${rom.fileName}")
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = if (compact) 5.dp else 7.dp,
                vertical = if (compact) 2.dp else 3.dp
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            if (isInspecting) {
                CircularProgressIndicator(
                    color = accentColor,
                    strokeWidth = 1.5.dp,
                    modifier = Modifier.size(if (compact) 9.dp else 11.dp)
                )
            } else {
                Icon(
                    imageVector = if (summary?.matchStatus == RaGameMatchStatus.HASH_MISMATCH) {
                        Icons.Default.Warning
                    } else {
                        Icons.Default.EmojiEvents
                    },
                    contentDescription = "RetroAchievements",
                    tint = accentColor,
                    modifier = Modifier.size(if (compact) 11.dp else 13.dp)
                )
            }
            Text(
                text = label,
                fontSize = if (compact) 9.5.sp else 10.5.sp,
                fontWeight = FontWeight.ExtraBold,
                color = if (summary?.matchStatus == RaGameMatchStatus.ACTIVE) Color(0xFFECEFF4) else accentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun LibraryQuickAchievementsDialog(
    rom: RomItem,
    systemTag: String,
    cleanRomTitles: Boolean,
    onInspectRomRetroAchievements: suspend (RomItem, String, Boolean) -> RaRomInspectionResult,
    onDismiss: () -> Unit
) {
    val vm: GameBoyViewModel = viewModel()
    val vmState by vm.uiState.collectAsStateWithLifecycle()
    var inspection by remember(rom.fileName, systemTag) { mutableStateOf<RaRomInspectionResult?>(null) }
    var isLoading by remember(rom.fileName, systemTag) { mutableStateOf(true) }
    var refreshTick by remember { mutableIntStateOf(0) }

    LaunchedEffect(rom.fileName, systemTag, refreshTick, vmState.raIsLoggedIn) {
        isLoading = true
        inspection = try {
            onInspectRomRetroAchievements(rom, systemTag, refreshTick > 0)
        } catch (_: Exception) {
            RaRomInspectionResult(
                romFileName = rom.fileName,
                systemTag = systemTag,
                matchStatus = RaGameMatchStatus.ERROR,
                statusDetail = "No se pudo consultar RetroAchievements."
            )
        }
        isLoading = false
    }

    GameAchievementsInspectionDialog(
        inspection = inspection,
        fallbackTitle = BoxartManager.cleanTitle(rom.fileName, cleanRomTitles),
        isHardcoreMode = vmState.raHardcoreMode,
        isLoading = isLoading,
        onRefresh = { refreshTick++ },
        onDismiss = onDismiss
    )
}

@Composable
fun RaLibraryScanProgressPill(
    current: Int,
    total: Int,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = Color(0xE61E222A),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, Color(0x88EBCB8B)),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                CircularProgressIndicator(
                    color = Color(0xFFEBCB8B),
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(14.dp)
                )
                Icon(
                    imageVector = Icons.Default.EmojiEvents,
                    contentDescription = null,
                    tint = Color(0xFFEBCB8B),
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = "Verificando logros ($current/$total)...",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFFECEFF4),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            TextButton(
                onClick = onCancel,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                modifier = Modifier
                    .defaultMinSize(minWidth = 48.dp, minHeight = 40.dp)
                    .testTag("library_stop_ra_scan_btn")
            ) {
                Text(
                    text = "Detener",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFBF616A)
                )
            }
        }
    }
}
