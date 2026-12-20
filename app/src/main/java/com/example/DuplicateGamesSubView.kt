package com.example

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.AutoDelete
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

private data class DuplicateSystemOption(
    val id: String,
    val displayName: String,
    val emoji: String
)

/**
 * Vista del Detector de Juegos Repetidos integrada dentro de RomConverterSubTab.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DuplicateGamesSubView(
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val systemOptions = remember {
        buildList {
            add(DuplicateSystemOption("ALL", "Todos los sistemas", "📚"))
            RetroSystemRegistry.systems.forEach { sys ->
                add(DuplicateSystemOption(sys.id, sys.displayName, sys.emoji))
            }
        }
    }

    var selectedSystemIdx by remember { mutableIntStateOf(0) }
    var systemMenuExpanded by remember { mutableStateOf(false) }

    var isScanning by remember { mutableStateOf(false) }
    var isDeleting by remember { mutableStateOf(false) }
    var hasScanned by remember { mutableStateOf(false) }
    var groups by remember { mutableStateOf<List<DuplicateGroup>>(emptyList()) }
    var selectedIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var showConfirmDeleteDialog by remember { mutableStateOf(false) }

    val selectedOption = systemOptions.getOrElse(selectedSystemIdx) { systemOptions.first() }

    val allEntriesById = remember(groups) { groups.flatMap { it.entries }.associateBy { it.id } }
    val selectedEntries = remember(selectedIds, allEntriesById) { selectedIds.mapNotNull { allEntriesById[it] } }
    val selectedReclaimBytes = remember(selectedEntries) { selectedEntries.sumOf { it.totalReclaimableBytes } }
    val totalPotentialSavings = remember(groups) { groups.sumOf { it.potentialSavingsBytes } }
    val groupsDeletingAllCopies = remember(groups, selectedIds) {
        groups.filter { grp -> grp.entries.isNotEmpty() && grp.entries.all { it.id in selectedIds } }
    }

    fun selectSafeDefaults(targetGroups: List<DuplicateGroup>): Set<String> {
        val autoSet = mutableSetOf<String>()
        for (grp in targetGroups) {
            if (!grp.kind.isSafeDefaultDelete) continue
            val keepId = grp.suggestedKeepId
            grp.entries.filter { it.id != keepId }.forEach { autoSet.add(it.id) }
        }
        return autoSet
    }

    fun runScan() {
        val appContext = context.applicationContext
        isScanning = true
        scope.launch {
            val found = withContext(Dispatchers.IO) {
                DuplicateGamesDetector.scanDuplicates(appContext, selectedOption.id)
            }
            groups = found
            selectedIds = selectSafeDefaults(found)
            hasScanned = true
            isScanning = false
        }
    }

    fun performDelete() {
        val appContext = context.applicationContext
        val toDelete = selectedEntries.toList()
        if (toDelete.isEmpty()) return
        isDeleting = true
        showConfirmDeleteDialog = false
        scope.launch {
            val summary = withContext(Dispatchers.IO) {
                DuplicateGamesDetector.deleteEntriesSafely(toDelete)
            }
            val refreshed = withContext(Dispatchers.IO) {
                DuplicateGamesDetector.scanDuplicates(appContext, selectedOption.id)
            }
            groups = refreshed
            selectedIds = selectSafeDefaults(refreshed)
            isDeleting = false
            val msg = buildString {
                append("Eliminados ${summary.deletedFilesCount} archivo(s) · Liberados ${formatRomBytes(summary.freedBytes)}")
                if (summary.failedCount > 0) append(" · ${summary.failedCount} fallo(s)")
            }
            Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF2E3440)),
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, Color(0xFFEBCB8B).copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth().testTag("duplicate_detector_info_card")
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.ContentCopy, contentDescription = null, tint = Color(0xFFEBCB8B), modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Detector de Juegos Repetidos", fontWeight = FontWeight.Bold, color = Color(0xFFECEFF4), fontSize = 14.sp)
                }
                Text(
                    "Localiza ROMs duplicadas en tus carpetas para recuperar espacio con seguridad:\n" +
                        "• Copias exactas: mismo tamaño + SHA-1 verificado, aunque tengan distinto nombre.\n" +
                        "• Distinto formato: conserva automáticamente el formato moderno (CHD > RVZ > GCZ > CSO > ZIP > ISO/CUE).\n" +
                        "• Otra región/revisión: se muestra como aviso y NUNCA se pre-selecciona para borrado.\n" +
                        "• Multidisco protegido: Disc 1 y Disc 2 nunca se consideran duplicados.",
                    fontSize = 11.sp,
                    color = Color(0xFFD8DEE9),
                    lineHeight = 15.sp
                )
            }
        }

        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF282C37)),
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, Color(0xFF4C566A)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("1. Carpeta a analizar", fontWeight = FontWeight.Bold, color = Color(0xFFECEFF4), fontSize = 13.sp)

                Box(modifier = Modifier.fillMaxWidth()) {
                    Surface(
                        color = Color(0xFF1E222A),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, Color(0xFF4C566A)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .clickable { systemMenuExpanded = true }
                            .testTag("duplicate_detector_system_dropdown")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${selectedOption.emoji} ${selectedOption.displayName}",
                                color = Color(0xFFECEFF4),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Icon(Icons.Default.ArrowDropDown, contentDescription = "Elegir sistema", tint = Color(0xFFEBCB8B))
                        }
                    }

                    DropdownMenu(expanded = systemMenuExpanded, onDismissRequest = { systemMenuExpanded = false }) {
                        systemOptions.forEachIndexed { idx, opt ->
                            DropdownMenuItem(
                                text = { Text("${opt.emoji} ${opt.displayName}", fontWeight = FontWeight.SemiBold, fontSize = 13.sp) },
                                onClick = {
                                    selectedSystemIdx = idx
                                    systemMenuExpanded = false
                                    hasScanned = false
                                    groups = emptyList()
                                    selectedIds = emptySet()
                                }
                            )
                        }
                    }
                }

                Button(
                    onClick = { runScan() },
                    enabled = !isScanning && !isDeleting,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFEBCB8B),
                        contentColor = Color(0xFF2E3440),
                        disabledContainerColor = Color(0xFF3B4252),
                        disabledContentColor = Color(0xFFB8C2D4)
                    ),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp).testTag("duplicate_detector_scan_button")
                ) {
                    if (isScanning) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color(0xFFB8C2D4), strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Analizando SHA-1 y formatos...", fontWeight = FontWeight.Bold)
                    } else {
                        Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Buscar duplicados", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        if (hasScanned) {
            if (groups.isEmpty()) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF282C37)),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, Color(0xFFA3BE8C).copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth().testTag("duplicate_detector_empty_card")
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null, tint = Color(0xFFA3BE8C), modifier = Modifier.size(22.dp))
                        Column {
                            Text("¡Biblioteca limpia!", color = Color(0xFFECEFF4), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            Text("No se detectaron juegos repetidos en ${selectedOption.displayName}.", color = Color(0xFFD8DEE9), fontSize = 11.sp)
                        }
                    }
                }
            } else {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF282C37)),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, Color(0xFF4C566A)),
                    modifier = Modifier.fillMaxWidth().testTag("duplicate_detector_summary_card")
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("2. Grupos encontrados (${groups.size})", color = Color(0xFFECEFF4), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                Text("Recuperable seguro: ~${formatRomBytes(totalPotentialSavings)}", color = Color(0xFFA3BE8C), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                            }
                            Surface(
                                color = Color(0xFFEBCB8B).copy(alpha = 0.16f),
                                shape = RoundedCornerShape(6.dp),
                                border = BorderStroke(1.dp, Color(0xFFEBCB8B).copy(alpha = 0.45f))
                            ) {
                                Text("${selectedEntries.size} marc.", color = Color(0xFFEBCB8B), fontSize = 10.5.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                            }
                        }

                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedButton(
                                onClick = { selectedIds = selectSafeDefaults(groups) },
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, Color(0xFFA3BE8C).copy(alpha = 0.7f)),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("duplicate_auto_select_safe_button")
                            ) {
                                Icon(Icons.Default.AutoDelete, contentDescription = null, tint = Color(0xFFA3BE8C), modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Auto-seleccionar seguros", color = Color(0xFFA3BE8C), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }

                            OutlinedButton(
                                onClick = { selectedIds = emptySet() },
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, Color(0xFF4C566A)),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("duplicate_deselect_all_button")
                            ) {
                                Text("Deseleccionar todo", color = Color(0xFFD8DEE9), fontSize = 11.sp, fontWeight = FontWeight.Medium)
                            }
                        }

                        if (groupsDeletingAllCopies.isNotEmpty()) {
                            Surface(
                                color = Color(0xFFBF616A).copy(alpha = 0.16f),
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, Color(0xFFBF616A).copy(alpha = 0.55f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(modifier = Modifier.padding(8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.WarningAmber, contentDescription = null, tint = Color(0xFFBF616A), modifier = Modifier.size(18.dp))
                                    Text("Atención: estás eliminando TODAS las copias en ${groupsDeletingAllCopies.size} grupo(s).", color = Color(0xFFECEFF4), fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }

                        Button(
                            onClick = { showConfirmDeleteDialog = true },
                            enabled = selectedEntries.isNotEmpty() && !isDeleting,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFFBF616A),
                                contentColor = Color.White,
                                disabledContainerColor = Color(0xFF3B4252),
                                disabledContentColor = Color(0xFFB8C2D4)
                            ),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp).testTag("duplicate_delete_selected_button")
                        ) {
                            if (isDeleting) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color(0xFFB8C2D4), strokeWidth = 2.dp)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Eliminando archivos...", fontWeight = FontWeight.Bold)
                            } else {
                                Icon(Icons.Default.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    "Eliminar seleccionados (${selectedEntries.size} · ${formatRomBytes(selectedReclaimBytes)})",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                groups.take(50).forEach { grp ->
                    val badgeColor = when (grp.kind) {
                        DuplicateMatchKind.EXACT_CONTENT -> Color(0xFFA3BE8C)
                        DuplicateMatchKind.SAME_TITLE_DIFF_FORMAT -> Color(0xFF88C0D0)
                        DuplicateMatchKind.SAME_TITLE_DIFF_REGION -> Color(0xFFEBCB8B)
                    }
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF282C37)),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth().testTag("duplicate_group_card_${grp.systemId}")
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${grp.systemEmoji} ${grp.displayTitle}",
                                    color = Color(0xFFECEFF4),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.5.sp,
                                    modifier = Modifier.weight(1f).padding(end = 6.dp),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Surface(
                                    color = badgeColor.copy(alpha = 0.16f),
                                    shape = RoundedCornerShape(6.dp),
                                    border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.55f))
                                ) {
                                    Text(grp.kind.label, color = badgeColor, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp))
                                }
                            }

                            HorizontalDivider(color = Color(0xFF3B4252), thickness = 0.5.dp)

                            grp.entries.forEach { entry ->
                                val isChecked = entry.id in selectedIds
                                val compCount = entry.companionFiles.size
                                val compText = if (compCount > 0) " + $compCount archivo(s) (${formatRomBytes(entry.totalReclaimableBytes)} total)" else ""

                                Surface(
                                    color = if (isChecked) Color(0xFF3B2428) else Color(0xFF1E222A),
                                    shape = RoundedCornerShape(8.dp),
                                    border = if (entry.isRecommendedKeep && !isChecked) BorderStroke(1.dp, Color(0xFFA3BE8C).copy(alpha = 0.45f)) else null,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .defaultMinSize(minHeight = 48.dp)
                                            .clickable { selectedIds = if (isChecked) selectedIds - entry.id else selectedIds + entry.id }
                                            .padding(horizontal = 6.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Checkbox(
                                            checked = isChecked,
                                            onCheckedChange = { checked -> selectedIds = if (checked) selectedIds + entry.id else selectedIds - entry.id },
                                            colors = CheckboxDefaults.colors(checkedColor = Color(0xFFBF616A), uncheckedColor = Color(0xFF81A1C1))
                                        )
                                        Column(modifier = Modifier.weight(1f).padding(end = 6.dp)) {
                                            Text(entry.file.name, color = Color(0xFFECEFF4), fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text("${entry.extension.uppercase(Locale.ROOT)} · ${formatRomBytes(entry.sizeBytes)}$compText", color = Color(0xFF9FB0C8), fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                        if (entry.isRecommendedKeep) {
                                            Surface(
                                                color = Color(0xFFA3BE8C).copy(alpha = 0.2f),
                                                shape = RoundedCornerShape(6.dp),
                                                border = BorderStroke(1.dp, Color(0xFFA3BE8C).copy(alpha = 0.65f))
                                            ) {
                                                Text("CONSERVAR", color = Color(0xFFA3BE8C), fontSize = 9.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (groups.size > 50) {
                    Text("Mostrando 50 de ${groups.size} grupos. Elimina este lote y vuelve a escanear para continuar.", color = Color(0xFF81A1C1), fontSize = 10.5.sp)
                }
            }
        }
    }

    if (showConfirmDeleteDialog) {
        val totalCompanions = selectedEntries.sumOf { it.companionFiles.size }
        AlertDialog(
            onDismissRequest = { showConfirmDeleteDialog = false },
            containerColor = Color(0xFF2E3440),
            shape = RoundedCornerShape(14.dp),
            icon = { Icon(Icons.Default.DeleteForever, contentDescription = null, tint = Color(0xFFBF616A), modifier = Modifier.size(28.dp)) },
            title = { Text("¿Eliminar ${selectedEntries.size} ROM(s) duplicada(s)?", color = Color(0xFFECEFF4), fontWeight = FontWeight.Bold, fontSize = 16.sp) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Se borrarán permanentemente ${selectedEntries.size} archivo(s)" +
                            (if (totalCompanions > 0) " y $totalCompanions archivo(s) asociado(s)" else "") +
                            ", liberando aproximadamente ${formatRomBytes(selectedReclaimBytes)}.",
                        color = Color(0xFFD8DEE9), fontSize = 12.5.sp, lineHeight = 17.sp
                    )
                    if (groupsDeletingAllCopies.isNotEmpty()) {
                        Text(
                            "⚠️ Cuidado: en ${groupsDeletingAllCopies.size} grupo(s) marcaste TODAS las copias existentes (${groupsDeletingAllCopies.joinToString { it.displayTitle }}).",
                            color = Color(0xFFEBCB8B), fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, lineHeight = 16.sp
                        )
                    }
                    Text("Esta acción no se puede deshacer.", color = Color(0xFFBF616A), fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                }
            },
            confirmButton = {
                Button(
                    onClick = { performDelete() },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFBF616A)),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("duplicate_confirm_delete_button")
                ) { Text("Sí, eliminar", color = Color.White, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { showConfirmDeleteDialog = false },
                    border = BorderStroke(1.dp, Color(0xFF4C566A)),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("duplicate_cancel_delete_button")
                ) { Text("Cancelar", color = Color(0xFFECEFF4), fontWeight = FontWeight.Medium) }
            }
        )
    }
}
