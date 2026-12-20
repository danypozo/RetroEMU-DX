package com.example

import android.content.res.Configuration
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

private fun getRomCountForSystem(state: EmulatorState, systemId: String): Int {
    return when (systemId.lowercase()) {
        "nes" -> state.nesRomList.size
        "gb" -> state.gbRomList.size
        "gbc" -> state.gbcRomList.size
        "gba" -> state.gbaRomList.size
        "snes" -> state.snesRomList.size
        "snes_msu1" -> state.snesMsu1RomList.size
        "satellaview" -> state.satellaviewRomList.size
        "sufami" -> state.sufamiRomList.size
        "megadrive_msu", "md_msu", "msumd" -> state.megadriveMsuRomList.size
        "sg1000" -> state.segaSg1000RomList.size
        "sms" -> state.segaMasterSystemRomList.size
        "gamegear" -> state.segaGameGearRomList.size
        "genesis", "megadrive" -> state.segaGenesisRomList.size
        "sega32x" -> state.sega32xRomList.size
        "pce" -> state.pceRomList.size
        "pcenginecd", "pcecd", "pce-cd" -> state.pceCdRomList.size
        "supergrafx" -> state.sgxRomList.size
        "ngp" -> state.ngpRomList.size
        "ngpc" -> state.ngpcRomList.size
        "wonderswan" -> state.wsRomList.size
        "wonderswancolor" -> state.wscRomList.size
        "atari2600" -> state.atari2600RomList.size
        "atari5200" -> state.atari5200RomList.size
        "atari7800" -> state.atari7800RomList.size
        "lynx", "atarilynx" -> state.atariLynxRomList.size
        "cps1" -> state.cps1RomList.size
        "cps2" -> state.cps2RomList.size
        "cps3" -> state.cps3RomList.size
        "segacd", "megacd" -> state.segacdRomList.size
        "n64" -> state.n64RomList.size
        "psx", "ps1" -> state.psxRomList.size
        "saturn" -> state.saturnRomList.size
        "dreamcast", "dc" -> state.dreamcastRomList.size
        "nds" -> state.ndsRomList.size
        "n3ds", "3ds" -> state.n3dsRomList.size
        "psp", "playstationportable" -> state.pspRomList.size
        "neogeo" -> state.neoGeoRomList.size
        "neogeocd", "neocd" -> state.neoGeoCdRomList.size
        "naomi" -> state.naomiRomList.size
        "naomi2" -> state.naomi2RomList.size
        "atomiswave" -> state.atomiswaveRomList.size
        "gc", "gamecube" -> state.gcRomList.size
        "gchd", "gamecubehd" -> state.gchdRomList.size
        "triforce", "segatriforce" -> state.triforceRomList.size
        "wii" -> state.wiiRomList.size
        else -> 0
    }
}

@Composable
fun LibraryRefreshSystemSelectorDialog(
    state: EmulatorState,
    onDismiss: () -> Unit,
    onConfirmRefreshAll: () -> Unit,
    onConfirmRefreshSelected: (Set<String>) -> Unit
) {
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE ||
        configuration.screenWidthDp > configuration.screenHeightDp
    val maxDialogHeight = (configuration.screenHeightDp * if (isLandscape) 0.90f else 0.84f).dp

    var searchQuery by rememberSaveable { mutableStateOf("") }
    var filterMode by rememberSaveable { mutableStateOf("ALL") } // "ALL", "WITH_GAMES", "SELECTED"
    var selectedSystemIds by remember { mutableStateOf<Set<String>>(emptySet()) }

    val allSystemsWithCounts = remember(
        state.nesRomList.size, state.gbRomList.size, state.gbcRomList.size, state.gbaRomList.size,
        state.snesRomList.size, state.snesMsu1RomList.size, state.satellaviewRomList.size, state.sufamiRomList.size,
        state.segaGenesisRomList.size, state.megadriveMsuRomList.size, state.segaSg1000RomList.size,
        state.segaMasterSystemRomList.size, state.segaGameGearRomList.size, state.sega32xRomList.size,
        state.segacdRomList.size, state.pceRomList.size, state.pceCdRomList.size, state.sgxRomList.size,
        state.ngpRomList.size, state.ngpcRomList.size, state.wsRomList.size, state.wscRomList.size,
        state.atari2600RomList.size, state.atari5200RomList.size, state.atari7800RomList.size, state.atariLynxRomList.size,
        state.cps1RomList.size, state.cps2RomList.size, state.cps3RomList.size, state.n64RomList.size,
        state.psxRomList.size, state.saturnRomList.size, state.dreamcastRomList.size, state.ndsRomList.size,
        state.n3dsRomList.size, state.pspRomList.size, state.neoGeoRomList.size, state.neoGeoCdRomList.size,
        state.naomiRomList.size, state.naomi2RomList.size, state.atomiswaveRomList.size,
        state.gcRomList.size, state.gchdRomList.size, state.triforceRomList.size, state.wiiRomList.size
    ) {
        RetroSystemRegistry.systems
            .map { sys -> sys to getRomCountForSystem(state, sys.id) }
            .sortedWith(
                compareByDescending<Pair<RetroSystem, Int>> { it.second > 0 }
                    .thenBy { it.first.displayName.lowercase() }
            )
    }

    val systemsWithGamesCount = remember(allSystemsWithCounts) {
        allSystemsWithCounts.count { it.second > 0 }
    }

    val filteredSystems = remember(allSystemsWithCounts, searchQuery, filterMode, selectedSystemIds) {
        val q = searchQuery.trim().lowercase()
        allSystemsWithCounts.filter { (sys, count) ->
            val matchesQuery = q.isEmpty() ||
                sys.displayName.lowercase().contains(q) ||
                sys.id.lowercase().contains(q)
            val matchesFilter = when (filterMode) {
                "WITH_GAMES" -> count > 0
                "SELECTED" -> sys.id in selectedSystemIds
                else -> true
            }
            matchesQuery && matchesFilter
        }
    }

    @Composable
    fun RefreshHeader(compact: Boolean = false) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(if (compact) 32.dp else 38.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(Color(0xFF2E3B4E), Color(0xFF243447))
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = null,
                        tint = Color(0xFFA3BE8C),
                        modifier = Modifier.size(if (compact) 18.dp else 22.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = "Refrescar Biblioteca",
                        fontWeight = FontWeight.Bold,
                        fontSize = if (compact) 14.5.sp else 16.sp,
                        color = Color(0xFFECEFF4),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Elige uno o varios sistemas, o actualiza todo",
                        fontSize = if (compact) 10.sp else 11.sp,
                        color = Color(0xFF88C0D0),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (!compact) {
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("btn_close_refresh_selector")
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Cerrar",
                        tint = Color(0xFFD8DEE9)
                    )
                }
            }
        }
    }

    @Composable
    fun RefreshAllBanner(compact: Boolean = false) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = Color(0xFF24332C),
            border = BorderStroke(1.dp, Color(0xFFA3BE8C).copy(alpha = 0.65f)),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .clickable { onConfirmRefreshAll() }
                .testTag("btn_refresh_all_systems")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = if (compact) 8.dp else 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.SelectAll,
                        contentDescription = null,
                        tint = Color(0xFFA3BE8C),
                        modifier = Modifier.size(if (compact) 18.dp else 20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "Todos los sistemas (${allSystemsWithCounts.size})",
                            fontWeight = FontWeight.Bold,
                            fontSize = if (compact) 12.sp else 13.sp,
                            color = Color(0xFFECEFF4),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Escaneo completo y gamelist.xml",
                            fontSize = if (compact) 9.5.sp else 10.5.sp,
                            color = Color(0xFFA3BE8C),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(modifier = Modifier.width(6.dp))
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color(0xFFA3BE8C)
                ) {
                    Text(
                        text = "TODOS",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFF1B2230),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }

    @Composable
    fun RefreshSearchField() {
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = {
                Text(
                    text = "Buscar sistema (ej. Mega Drive, SNES...)",
                    fontSize = 11.5.sp,
                    color = Color(0xFF81A1C1),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = "Buscar sistema",
                    tint = Color(0xFF88C0D0),
                    modifier = Modifier.size(18.dp)
                )
            },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(
                        onClick = { searchQuery = "" },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Limpiar búsqueda",
                            tint = Color(0xFFD8DEE9),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            },
            singleLine = true,
            textStyle = TextStyle(fontSize = 12.sp, color = Color(0xFFECEFF4)),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("input_search_refresh_system"),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = Color(0xFFECEFF4),
                unfocusedTextColor = Color(0xFFECEFF4),
                focusedBorderColor = Color(0xFF88C0D0),
                unfocusedBorderColor = Color(0xFF4C566A),
                focusedContainerColor = Color(0xFF141924),
                unfocusedContainerColor = Color(0xFF141924)
            )
        )
    }

    @Composable
    fun RefreshFilterChips() {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FilterChip(
                selected = filterMode == "ALL",
                onClick = { filterMode = "ALL" },
                label = {
                    Text(
                        "Todos (${allSystemsWithCounts.size})",
                        fontSize = 11.sp,
                        maxLines = 1,
                        softWrap = false
                    )
                },
                modifier = Modifier.testTag("chip_refresh_filter_all"),
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = Color(0xFF5E81AC),
                    selectedLabelColor = Color.White,
                    containerColor = Color(0xFF282C37),
                    labelColor = Color(0xFFD8DEE9)
                )
            )
            FilterChip(
                selected = filterMode == "WITH_GAMES",
                onClick = { filterMode = "WITH_GAMES" },
                label = {
                    Text(
                        "Con juegos ($systemsWithGamesCount)",
                        fontSize = 11.sp,
                        maxLines = 1,
                        softWrap = false
                    )
                },
                modifier = Modifier.testTag("chip_refresh_filter_with_games"),
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = Color(0xFF88C0D0),
                    selectedLabelColor = Color(0xFF1B2230),
                    containerColor = Color(0xFF282C37),
                    labelColor = Color(0xFFD8DEE9)
                )
            )
            if (selectedSystemIds.isNotEmpty()) {
                FilterChip(
                    selected = filterMode == "SELECTED",
                    onClick = { filterMode = if (filterMode == "SELECTED") "ALL" else "SELECTED" },
                    label = {
                        Text(
                            "Elegidos (${selectedSystemIds.size})",
                            fontSize = 11.sp,
                            maxLines = 1,
                            softWrap = false
                        )
                    },
                    modifier = Modifier.testTag("chip_refresh_filter_selected"),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = Color(0xFFA3BE8C),
                        selectedLabelColor = Color(0xFF1B2230),
                        containerColor = Color(0xFF282C37),
                        labelColor = Color(0xFFA3BE8C)
                    )
                )
                TextButton(
                    onClick = {
                        selectedSystemIds = emptySet()
                        if (filterMode == "SELECTED") filterMode = "ALL"
                    },
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                    modifier = Modifier.testTag("btn_clear_refresh_selection")
                ) {
                    Text("Limpiar", fontSize = 11.sp, color = Color(0xFFBF616A))
                }
            }
        }
    }

    @Composable
    fun RefreshSystemsList(modifier: Modifier = Modifier) {
        if (filteredSystems.isEmpty()) {
            Box(
                modifier = modifier
                    .fillMaxWidth()
                    .heightIn(min = 100.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "No hay sistemas que coincidan con el filtro",
                    fontSize = 12.sp,
                    color = Color(0xFF81A1C1)
                )
            }
        } else {
            LazyColumn(
                modifier = modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(filteredSystems, key = { it.first.id }) { (sys, romCount) ->
                    val isSelected = sys.id in selectedSystemIds
                    val toggleSelection = {
                        selectedSystemIds = if (isSelected) {
                            selectedSystemIds - sys.id
                        } else {
                            selectedSystemIds + sys.id
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (isSelected) Color(0xFF273647) else Color(0xFF242936),
                        border = BorderStroke(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) Color(0xFF88C0D0) else Color(0xFF3B4252)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { toggleSelection() }
                            .testTag("refresh_system_item_${sys.id}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = isSelected,
                                onCheckedChange = { toggleSelection() },
                                colors = CheckboxDefaults.colors(
                                    checkedColor = Color(0xFF88C0D0),
                                    uncheckedColor = Color(0xFF6B778D),
                                    checkmarkColor = Color(0xFF1B2230)
                                ),
                                modifier = Modifier.size(26.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(sys.badgeColor.copy(alpha = 0.22f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = sys.emoji,
                                    fontSize = 14.sp
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = sys.displayName,
                                    fontSize = 12.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = Color(0xFFECEFF4),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (romCount > 0) "$romCount juegos" else "Sin juegos en caché",
                                    fontSize = 10.sp,
                                    color = if (romCount > 0) Color(0xFF88C0D0) else Color(0xFF81A1C1).copy(alpha = 0.7f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = "Seleccionado",
                                    tint = Color(0xFFA3BE8C),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    @Composable
    fun RefreshFooterActions() {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedButton(
                onClick = onDismiss,
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, Color(0xFF4C566A)),
                modifier = Modifier
                    .weight(0.9f)
                    .heightIn(min = 48.dp)
                    .testTag("btn_cancel_refresh_selector")
            ) {
                Text("Cancelar", fontSize = 12.sp, color = Color(0xFFD8DEE9), maxLines = 1)
            }
            Button(
                onClick = { onConfirmRefreshSelected(selectedSystemIds) },
                enabled = selectedSystemIds.isNotEmpty(),
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF88C0D0),
                    disabledContainerColor = Color(0xFF3B4252),
                    contentColor = Color(0xFF1B2230),
                    disabledContentColor = Color(0xFF81A1C1)
                ),
                modifier = Modifier
                    .weight(1.4f)
                    .heightIn(min = 48.dp)
                    .testTag("btn_confirm_refresh_selected")
            ) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = when (selectedSystemIds.size) {
                        0 -> "Elige sistema"
                        1 -> "Refrescar 1"
                        else -> "Refrescar (${selectedSystemIds.size})"
                    },
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = Color(0xFF1B2230),
            border = BorderStroke(1.dp, Color(0xFF88C0D0).copy(alpha = 0.45f)),
            tonalElevation = 8.dp,
            modifier = Modifier
                .fillMaxWidth(if (isLandscape) 0.96f else 0.94f)
                .widthIn(max = if (isLandscape) 900.dp else 560.dp)
                .heightIn(max = maxDialogHeight)
                .testTag("dialog_refresh_library_selector")
        ) {
            if (isLandscape) {
                // Ergonomic 2-column landscape layout so systems list and actions are always visible
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = maxDialogHeight)
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Left column: header, quick "Todos" action, search, filters, and pinned footer buttons
                    Column(
                        modifier = Modifier
                            .weight(0.45f)
                            .fillMaxHeight(),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f, fill = false)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            RefreshHeader(compact = true)
                            RefreshAllBanner(compact = true)
                            RefreshSearchField()
                            RefreshFilterChips()
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        RefreshFooterActions()
                    }

                    VerticalDivider(color = Color(0xFF3B4252), thickness = 1.dp)

                    // Right column: title bar with close X + full-height scrollable systems checklist
                    Column(
                        modifier = Modifier
                            .weight(0.55f)
                            .fillMaxHeight(),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Sistemas (${filteredSystems.size})",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF88C0D0)
                            )
                            IconButton(
                                onClick = onDismiss,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("btn_close_refresh_selector")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Cerrar",
                                    tint = Color(0xFFD8DEE9)
                                )
                            }
                        }
                        RefreshSystemsList(modifier = Modifier.weight(1f))
                    }
                }
            } else {
                // Standard single-column portrait layout
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    RefreshHeader(compact = false)
                    RefreshAllBanner(compact = false)
                    HorizontalDivider(color = Color(0xFF3B4252), thickness = 0.5.dp)
                    RefreshSearchField()
                    RefreshFilterChips()
                    RefreshSystemsList(modifier = Modifier.weight(1f, fill = false))
                    HorizontalDivider(color = Color(0xFF3B4252), thickness = 0.5.dp)
                    RefreshFooterActions()
                }
            }
        }
    }
}
