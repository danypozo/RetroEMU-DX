package com.example

import android.content.res.Configuration
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage

private sealed class ResumeOption {
    data class Savestate(val slotInfo: SaveSlotInfo, val isLatest: Boolean) : ResumeOption()
    object Sram : ResumeOption()
    object FreshStart : ResumeOption()
}

@Composable
fun ResumeGameDialog(
    status: RomSavesStatus,
    onDismiss: () -> Unit,
    onResumeSavestate: (SaveSlotInfo) -> Unit,
    onResumeSram: () -> Unit,
    onFreshStart: () -> Unit
) {
    val displayTitle = remember(status.rom) {
        BoxartManager.cleanTitle(status.rom.internalTitle.ifBlank { status.rom.fileName })
    }
    val availableSlotsSorted = remember(status.availableSlots) {
        status.availableSlots.sortedBy { it.slot }
    }
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE ||
        configuration.screenWidthDp > configuration.screenHeightDp

    // Build flattened list of options for Gamepad D-pad & Button A navigation
    val options = remember(availableSlotsSorted, status.hasSram) {
        val list = mutableListOf<ResumeOption>()
        availableSlotsSorted.forEach { slotInfo ->
            val isLatest = slotInfo.slot == status.latestSaveSlot?.slot
            list.add(ResumeOption.Savestate(slotInfo, isLatest))
        }
        if (status.hasSram) {
            list.add(ResumeOption.Sram)
        }
        list.add(ResumeOption.FreshStart)
        list
    }

    val initialIndex = remember(options) {
        val latestIdx = options.indexOfFirst { it is ResumeOption.Savestate && it.isLatest }
        if (latestIdx != -1) latestIdx else 0
    }
    var selectedIndex by remember { mutableIntStateOf(initialIndex) }
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = Color(0xFF242933),
            border = BorderStroke(1.dp, Color(0xFF4C566A)),
            modifier = Modifier
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .widthIn(min = 340.dp, max = if (isLandscape) 780.dp else 440.dp)
                .fillMaxWidth(if (isLandscape) 0.90f else 0.94f)
                .focusRequester(focusRequester)
                .focusable()
                .onPreviewKeyEvent { keyEvent ->
                    if (keyEvent.type == KeyEventType.KeyDown) {
                        when (keyEvent.key) {
                            Key.DirectionUp, Key.W -> {
                                if (options.isNotEmpty()) {
                                    selectedIndex = (selectedIndex - 1 + options.size) % options.size
                                }
                                true
                            }
                            Key.DirectionDown, Key.S -> {
                                if (options.isNotEmpty()) {
                                    selectedIndex = (selectedIndex + 1) % options.size
                                }
                                true
                            }
                            Key.DirectionRight, Key.D -> {
                                if (isLandscape && availableSlotsSorted.isNotEmpty()) {
                                    val firstRightColIdx = availableSlotsSorted.size
                                    if (selectedIndex < firstRightColIdx && firstRightColIdx in options.indices) {
                                        selectedIndex = firstRightColIdx
                                    }
                                }
                                true
                            }
                            Key.DirectionLeft, Key.A -> {
                                if (isLandscape && availableSlotsSorted.isNotEmpty()) {
                                    val firstRightColIdx = availableSlotsSorted.size
                                    if (selectedIndex >= firstRightColIdx) {
                                        selectedIndex = initialIndex.coerceIn(0, (firstRightColIdx - 1).coerceAtLeast(0))
                                    }
                                }
                                true
                            }
                            Key.ButtonA,
                            Key.DirectionCenter,
                            Key.Enter,
                            Key.NumPadEnter,
                            Key.Spacebar,
                            Key.ButtonX -> {
                                if (selectedIndex in options.indices) {
                                    when (val opt = options[selectedIndex]) {
                                        is ResumeOption.Savestate -> onResumeSavestate(opt.slotInfo)
                                        is ResumeOption.Sram -> onResumeSram()
                                        is ResumeOption.FreshStart -> onFreshStart()
                                    }
                                }
                                true
                            }
                            Key.ButtonB,
                            Key.Back,
                            Key.Escape -> {
                                onDismiss()
                                true
                            }
                            else -> false
                        }
                    } else {
                        false
                    }
                }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = Color(0xFF3B4252),
                            modifier = Modifier.size(36.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Default.SportsEsports,
                                    contentDescription = null,
                                    tint = Color(0xFF88C0D0),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "¿Cómo deseas iniciar la partida?",
                                fontWeight = FontWeight.Black,
                                fontSize = 15.sp,
                                color = Color(0xFFECEFF4)
                            )
                            Text(
                                text = displayTitle,
                                fontSize = 12.sp,
                                color = Color(0xFF88C0D0),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            Icons.Default.Close,
                            contentDescription = "Cerrar",
                            tint = Color(0xFFD8DEE9),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                HorizontalDivider(
                    color = Color(0x334C566A),
                    modifier = Modifier.padding(vertical = 8.dp)
                )

                val renderSavestatesSection: @Composable () -> Unit = {
                    if (availableSlotsSorted.isNotEmpty()) {
                        Text(
                            text = "ESTADOS RÁPIDOS (SAVESTATES)",
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF88C0D0),
                            letterSpacing = 0.5.sp
                        )

                        availableSlotsSorted.forEachIndexed { slotIdx, slotInfo ->
                            val isLatest = slotInfo.slot == status.latestSaveSlot?.slot
                            val isFocused = selectedIndex == slotIdx

                            Surface(
                                onClick = {
                                    selectedIndex = slotIdx
                                    onResumeSavestate(slotInfo)
                                },
                                shape = RoundedCornerShape(10.dp),
                                color = when {
                                    isFocused -> Color(0xFF3B4252)
                                    isLatest -> Color(0xFF2E3440)
                                    else -> Color(0xFF1E222A)
                                },
                                border = BorderStroke(
                                    if (isFocused) 2.dp else if (isLatest) 1.5.dp else 1.dp,
                                    if (isFocused) Color(0xFF88C0D0) else if (isLatest) Color(0xFF88C0D0).copy(alpha = 0.7f) else Color(0xFF3B4252)
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    // Screenshot or Bolt Icon
                                    if (slotInfo.thumbnailFile != null && slotInfo.thumbnailFile.exists() && slotInfo.thumbnailFile.length() > 0) {
                                        AsyncImage(
                                            model = slotInfo.thumbnailFile,
                                            contentDescription = "Captura savestate ranura ${slotInfo.slot}",
                                            modifier = Modifier
                                                .size(52.dp, 42.dp)
                                                .background(Color(0xFF2E3440), RoundedCornerShape(6.dp))
                                                .border(1.dp, if (isFocused || isLatest) Color(0xFF88C0D0) else Color(0xFF4C566A), RoundedCornerShape(6.dp)),
                                            contentScale = ContentScale.Crop
                                        )
                                    } else {
                                        Surface(
                                            color = if (isFocused || isLatest) Color(0xFF5E81AC) else Color(0xFF3B4252),
                                            shape = RoundedCornerShape(6.dp),
                                            modifier = Modifier.size(52.dp, 42.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    Icons.Default.Bolt,
                                                    contentDescription = null,
                                                    tint = Color.White,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                        }
                                    }

                                    Spacer(modifier = Modifier.width(10.dp))

                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = "Ranura ${slotInfo.slot}",
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 13.sp,
                                                color = Color(0xFFECEFF4)
                                            )
                                            if (isLatest) {
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Surface(
                                                    color = Color(0xFF88C0D0),
                                                    shape = RoundedCornerShape(4.dp)
                                                ) {
                                                    Text(
                                                        text = "RECIENTE",
                                                        fontSize = 8.sp,
                                                        fontWeight = FontWeight.Black,
                                                        color = Color(0xFF242933),
                                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                                    )
                                                }
                                            }
                                        }
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.padding(top = 2.dp)
                                        ) {
                                            Icon(
                                                Icons.Default.Schedule,
                                                contentDescription = null,
                                                tint = if (isLatest || isFocused) Color(0xFFA3BE8C) else Color(0xFF88C0D0),
                                                modifier = Modifier.size(11.dp)
                                            )
                                            Spacer(modifier = Modifier.width(3.dp))
                                            Text(
                                                text = slotInfo.formattedDate,
                                                fontSize = 11.sp,
                                                color = if (isLatest || isFocused) Color(0xFFA3BE8C) else Color(0xFFD8DEE9)
                                            )
                                        }
                                    }

                                    Surface(
                                        shape = CircleShape,
                                        color = if (isFocused || isLatest) Color(0xFF88C0D0) else Color(0xFF3B4252),
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                Icons.Default.PlayArrow,
                                                contentDescription = "Cargar",
                                                tint = if (isFocused || isLatest) Color(0xFF242933) else Color(0xFFECEFF4),
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                val renderSessionSection: @Composable () -> Unit = {
                    Text(
                        text = "ARRANQUE Y SESIÓN DEL SISTEMA",
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFD8DEE9),
                        letterSpacing = 0.5.sp
                    )

                    if (status.hasSram) {
                        val sramIdx = options.indexOfFirst { it is ResumeOption.Sram }
                        val isSramFocused = selectedIndex == sramIdx
                        Surface(
                            onClick = {
                                if (sramIdx != -1) selectedIndex = sramIdx
                                onResumeSram()
                            },
                            shape = RoundedCornerShape(10.dp),
                            color = if (isSramFocused) Color(0xFF3B4252) else Color(0xFF1E222A),
                            border = BorderStroke(
                                if (isSramFocused) 2.dp else 1.dp,
                                if (isSramFocused) Color(0xFFA3BE8C) else Color(0xFF3B4252)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    color = if (isSramFocused) Color(0xFFA3BE8C) else Color(0xFF3B4252),
                                    shape = RoundedCornerShape(6.dp),
                                    modifier = Modifier.size(52.dp, 42.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            Icons.Default.Save,
                                            contentDescription = null,
                                            tint = if (isSramFocused) Color(0xFF242933) else Color.White,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Continuar Batería / Memory Card",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        color = Color(0xFFECEFF4)
                                    )
                                    Text(
                                        text = "Arranque nativo conservando partida interna (.srm)",
                                        fontSize = 11.sp,
                                        color = Color(0xFFA3BE8C)
                                    )
                                }
                                Surface(
                                    shape = CircleShape,
                                    color = if (isSramFocused) Color(0xFFA3BE8C) else Color(0xFF3B4252),
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            Icons.Default.PlayArrow,
                                            contentDescription = "Continuar SRAM",
                                            tint = if (isSramFocused) Color(0xFF242933) else Color(0xFFECEFF4),
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Fresh Start Option
                    val freshStartIdx = options.indexOfFirst { it is ResumeOption.FreshStart }
                    val isFreshFocused = selectedIndex == freshStartIdx

                    Surface(
                        onClick = {
                            if (freshStartIdx != -1) selectedIndex = freshStartIdx
                            onFreshStart()
                        },
                        shape = RoundedCornerShape(10.dp),
                        color = if (isFreshFocused) Color(0xFF3B4252) else Color(0xFF1E222A),
                        border = BorderStroke(
                            if (isFreshFocused) 2.dp else 1.dp,
                            if (isFreshFocused) Color(0xFF88C0D0) else Color(0xFF3B4252)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                color = if (isFreshFocused) Color(0xFF5E81AC) else Color(0xFF3B4252),
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier.size(52.dp, 42.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        Icons.Default.RestartAlt,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Iniciar desde el Principio",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = Color(0xFFECEFF4)
                                )
                                Text(
                                    text = "Sin cargar savestate previo (Pantalla de título)",
                                    fontSize = 11.sp,
                                    color = Color(0xFF88C0D0)
                                )
                            }
                            Surface(
                                shape = CircleShape,
                                color = if (isFreshFocused) Color(0xFF88C0D0) else Color(0xFF3B4252),
                                modifier = Modifier.size(28.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        Icons.Default.PlayArrow,
                                        contentDescription = "Iniciar",
                                        tint = if (isFreshFocused) Color(0xFF242933) else Color(0xFFECEFF4),
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // 2-Column Layout in Landscape when Savestates exist, otherwise 1-Column
                val resumeScrollMaxHeight = (configuration.screenHeightDp * 0.52f).dp.coerceIn(135.dp, 260.dp)
                if (isLandscape && availableSlotsSorted.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = resumeScrollMaxHeight),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1.1f)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            renderSavestatesSection()
                        }

                        Column(
                            modifier = Modifier
                                .weight(0.9f)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            renderSessionSection()
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = if (isLandscape) resumeScrollMaxHeight else 420.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        renderSavestatesSection()
                        renderSessionSection()
                    }
                }

                // Footer Actions
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isLandscape) "Usa D-Pad (↑↓←→) + [A] para seleccionar" else "Usa D-Pad + [A] para seleccionar",
                        color = Color(0xFF88C0D0),
                        fontSize = 11.sp
                    )

                    TextButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = "Cancelar (B)",
                            color = Color(0xFFD8DEE9),
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp
                        )
                    }
                }
            }
        }
    }
}

// -------------------------------------------------------------
// SEARCH ROM DIALOG POPUP
// -------------------------------------------------------------
@Composable
fun SearchRomDialog(
    initialQuery: String,
    onDismiss: () -> Unit,
    onApplySearch: (String) -> Unit
) {
    var queryText by remember { mutableStateOf(initialQuery) }
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

    val config = LocalConfiguration.current
    val isLandscapeSearch = config.orientation == Configuration.ORIENTATION_LANDSCAPE ||
        config.screenWidthDp > config.screenHeightDp

    AlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
        modifier = Modifier
            .fillMaxWidth(if (isLandscapeSearch) 0.72f else 0.92f)
            .widthIn(max = 520.dp),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Search, contentDescription = null, tint = Color(0xFF88C0D0))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Buscar Juego", fontWeight = FontWeight.Bold, color = Color(0xFFECEFF4), fontSize = 16.sp)
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Busca por nombre o similitud en este sistema (ej: Sonic):",
                    fontSize = 12.sp,
                    color = Color(0xFFD8DEE9)
                )

                OutlinedTextField(
                    value = queryText,
                    onValueChange = { queryText = it },
                    placeholder = { Text("Ej: Sonic...", color = Color(0xFF4C566A), fontSize = 13.sp) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { onApplySearch(queryText) }),
                    trailingIcon = {
                        if (queryText.isNotBlank()) {
                            IconButton(onClick = { queryText = "" }) {
                                Icon(Icons.Default.Clear, contentDescription = "Limpiar", tint = Color(0xFFD8DEE9))
                            }
                        }
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color(0xFF88C0D0),
                        unfocusedBorderColor = Color(0xFF4C566A),
                        focusedTextColor = Color(0xFFECEFF4),
                        unfocusedTextColor = Color(0xFFECEFF4),
                        cursorColor = Color(0xFF88C0D0)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester)
                        .testTag("search_dialog_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onApplySearch(queryText) },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF88C0D0))
            ) {
                Text("Buscar", color = Color(0xFF2E3440), fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = {
                onApplySearch("")
            }) {
                Text("Limpiar Filtro", color = Color(0xFFBF616A))
            }
        },
        containerColor = Color(0xFF2E3440)
    )
}
