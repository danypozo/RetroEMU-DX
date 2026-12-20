package com.example

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Compress
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PlaylistPlay
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Subpestaña "🗜️ Conversor de ROMs" dentro de Ajustes -> Rutas.
 * Incluye dos modos internos sin añadir parámetros a SettingsScreen:
 * 1) Conversor: CHD v5, RVZ v1 (GC/Triforce/Wii ISO & WBFS), CSO v1, ZIP y M3U.
 * 2) Duplicados: Detector inteligente de juegos repetidos.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RomConverterSubTab(
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val convState by RomConversionStateHolder.state.collectAsState()

    var activeToolMode by remember { mutableIntStateOf(0) } // 0 = Conversor, 1 = Duplicados

    val systemOptions = remember { RomConverterScanner.getSelectableSystems() }
    var selectedSystemIdx by remember { mutableIntStateOf(0) }
    var systemMenuExpanded by remember { mutableStateOf(false) }

    var compressionLevel by remember { mutableIntStateOf(6) } // 1 = rápido, 6 = equilibrado, 9 = máximo
    var deleteOriginalAfterVerify by remember { mutableStateOf(false) }

    var isScanning by remember { mutableStateOf(false) }
    var hasScanned by remember { mutableStateOf(false) }
    var candidates by remember { mutableStateOf<List<RomConversionCandidate>>(emptyList()) }
    var selectedIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var m3uGroups by remember { mutableStateOf<List<MultiDiscGroup>>(emptyList()) }

    var pendingStartAction by remember { mutableStateOf<(() -> Unit)?>(null) }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { _ ->
        pendingStartAction?.invoke()
        pendingStartAction = null
    }

    fun launchWithNotificationPermission(action: () -> Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            pendingStartAction = action
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            action()
        }
    }

    val selectedOption = systemOptions.getOrElse(selectedSystemIdx) { systemOptions.first() }

    fun runScan() {
        val appContext = context.applicationContext
        isScanning = true
        scope.launch {
            val (foundCandidates, foundGroups) = withContext(Dispatchers.IO) {
                val c = RomConverterScanner.scanCandidates(appContext, selectedOption.id)
                val g = RomConverterScanner.scanMultiDiscGroups(appContext, selectedOption.id)
                c to g
            }
            candidates = foundCandidates
            selectedIds = foundCandidates.map { it.id }.toSet()
            m3uGroups = foundGroups
            hasScanned = true
            isScanning = false
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // =====================================================================
        // SELECTOR DE MODO: CONVERSOR / DUPLICADOS
        // =====================================================================
        Row(
            modifier = Modifier.fillMaxWidth().testTag("rom_converter_mode_toggle_row"),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val isConverter = activeToolMode == 0
            Surface(
                color = if (isConverter) Color(0xFF88C0D0) else Color(0xFF2E3440),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, if (isConverter) Color(0xFF88C0D0) else Color(0xFF4C566A)),
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 48.dp)
                    .clickable { activeToolMode = 0 }
                    .testTag("rom_converter_mode_converter_tab")
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp)) {
                    Text(
                        text = "🗜️ Conversor",
                        color = if (isConverter) Color(0xFF2E3440) else Color(0xFFD8DEE9),
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            val isDuplicates = activeToolMode == 1
            Surface(
                color = if (isDuplicates) Color(0xFFEBCB8B) else Color(0xFF2E3440),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, if (isDuplicates) Color(0xFFEBCB8B) else Color(0xFF4C566A)),
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 48.dp)
                    .clickable { activeToolMode = 1 }
                    .testTag("rom_converter_mode_duplicates_tab")
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp)) {
                    Text(
                        text = "🔁 Duplicados",
                        color = if (isDuplicates) Color(0xFF2E3440) else Color(0xFFD8DEE9),
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        if (activeToolMode == 1) {
            DuplicateGamesSubView()
            return@Column
        }

        // =====================================================================
        // TARJETA INFORMATIVA
        // =====================================================================
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF2E3440)),
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, Color(0xFF88C0D0).copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth().testTag("rom_converter_info_card")
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.Compress,
                        contentDescription = null,
                        tint = Color(0xFF88C0D0),
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        "Conversor y Compresor de ROMs",
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFECEFF4),
                        fontSize = 14.sp
                    )
                }
                Text(
                    "Convierte tus juegos en segundo plano con verificación automática de integridad:\n" +
                        "• GameCube / Triforce / Wii: ISO / GCM / WBFS → RVZ v1 (Zstd + verificación SHA-1).\n" +
                        "• Sistemas de CD (PSX, Saturn, Dreamcast, Sega CD, PCE CD, Neo Geo CD): CUE / GDI / ISO → CHD v5 (SHA-1 y CRC-16).\n" +
                        "• Sony PSP: ISO ↔ CSO v1 (CISO verificado con CRC-32).\n" +
                        "• Cartuchos y portátiles: ROM → ZIP (CRC-32 verificado).\n" +
                        "• Multidisco: Generador automático de listas .m3u.\n\n" +
                        "La barra de progreso aparece en la notificación de la app y en una ventana flotante ocultable.",
                    fontSize = 11.sp,
                    color = Color(0xFFD8DEE9),
                    lineHeight = 15.sp
                )
            }
        }

        // =====================================================================
        // PROGRESO EN CURSO (SI HAY UN TRABAJO ACTIVO)
        // =====================================================================
        if (convState.isActive) {
            val pct = (convState.overallProgress * 100f).toInt().coerceIn(0, 100)
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF242933)),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, Color(0xFF88C0D0)),
                modifier = Modifier.fillMaxWidth().testTag("rom_converter_active_card")
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${convState.jobTitle} (${convState.currentFileIndex}/${convState.totalFiles}) · $pct%",
                            color = Color(0xFFECEFF4),
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.5.sp,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = convState.formatBadge,
                            color = Color(0xFF88C0D0),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = convState.currentFileName,
                        color = Color(0xFFD8DEE9),
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    LinearProgressIndicator(
                        progress = { convState.overallProgress.coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = Color(0xFF88C0D0),
                        trackColor = Color(0xFF3B4252)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { RomConversionStateHolder.setOverlayHidden(!convState.isOverlayHidden) },
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, Color(0xFF88C0D0).copy(alpha = 0.6f)),
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("rom_converter_toggle_overlay_button")
                        ) {
                            Icon(
                                if (convState.isOverlayHidden) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                contentDescription = null,
                                tint = Color(0xFF88C0D0),
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                if (convState.isOverlayHidden) "Mostrar ventana" else "Ocultar ventana",
                                color = Color(0xFFECEFF4),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Button(
                            onClick = { RomConversionStateHolder.requestCancelConfirmation() },
                            enabled = convState.status == ConversionStatus.RUNNING,
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFBF616A)),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("rom_converter_inline_cancel_button")
                        ) {
                            Icon(Icons.Default.Close, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Cancelar", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // =====================================================================
        // SELECTOR DE SISTEMA Y OPCIONES
        // =====================================================================
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF282C37)),
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, Color(0xFF4C566A)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("1. Sistema y Opciones", fontWeight = FontWeight.Bold, color = Color(0xFFECEFF4), fontSize = 13.sp)

                Box(modifier = Modifier.fillMaxWidth()) {
                    Surface(
                        color = Color(0xFF1E222A),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, Color(0xFF4C566A)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .clickable { systemMenuExpanded = true }
                            .testTag("rom_converter_system_dropdown")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${selectedOption.emoji} ${selectedOption.displayName}",
                                    color = Color(0xFFECEFF4),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = selectedOption.recommendedLabel,
                                    color = if (selectedOption.isRvzOnlyNotice) Color(0xFFEBCB8B) else Color(0xFFA3BE8C),
                                    fontSize = 10.5.sp
                                )
                            }
                            Icon(Icons.Default.ArrowDropDown, contentDescription = "Elegir sistema", tint = Color(0xFF88C0D0))
                        }
                    }

                    DropdownMenu(
                        expanded = systemMenuExpanded,
                        onDismissRequest = { systemMenuExpanded = false }
                    ) {
                        systemOptions.forEachIndexed { idx, opt ->
                            DropdownMenuItem(
                                text = {
                                    Column {
                                        Text("${opt.emoji} ${opt.displayName}", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                        Text(opt.recommendedLabel, fontSize = 10.sp, color = Color(0xFF5E81AC))
                                    }
                                },
                                onClick = {
                                    selectedSystemIdx = idx
                                    systemMenuExpanded = false
                                    hasScanned = false
                                    candidates = emptyList()
                                    m3uGroups = emptyList()
                                    selectedIds = emptySet()
                                }
                            )
                        }
                    }
                }

                if (selectedOption.id in RomConverterScanner.RVZ_INFO_SYSTEMS) {
                    val noticeText = if (selectedOption.id == "wii") {
                        "Wii (ISO / WBFS → RVZ v1): Se eliminan los bloques de ceros (gran ahorro en .wbfs recortados) y se comprime con Zstd. Nota: las ISO crudas cifradas de Wii solo reducen en zonas vacías porque no se incluyen claves propietarias de Nintendo; para máximo ratio en ISO cifrada puedes usar Dolphin."
                    } else {
                        "GameCube / Triforce (ISO / GCM → RVZ v1): Compresión Zstd sin cifrar + bloques vacíos a 0 bytes + verificación SHA-1 y de bloques completa, compatible con Dolphin."
                    }
                    Surface(
                        color = Color(0xFF88C0D0).copy(alpha = 0.12f),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, Color(0xFF88C0D0).copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(modifier = Modifier.padding(10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Default.Info, contentDescription = null, tint = Color(0xFF88C0D0), modifier = Modifier.size(18.dp))
                            Text(noticeText, color = Color(0xFFECEFF4), fontSize = 11.sp, lineHeight = 15.sp)
                        }
                    }
                }

                // Nivel de compresión
                Text("Nivel de compresión (RVZ / CHD / CSO / ZIP):", color = Color(0xFFD8DEE9), fontSize = 11.5.sp, fontWeight = FontWeight.Medium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        1 to "Rápido (1)",
                        6 to "Equilibrado (6)",
                        9 to "Máximo (9)"
                    ).forEach { (lvl, label) ->
                        FilterChip(
                            selected = compressionLevel == lvl,
                            onClick = { compressionLevel = lvl },
                            label = { Text(label, fontSize = 11.sp, fontWeight = FontWeight.SemiBold) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = Color(0xFF5E81AC),
                                selectedLabelColor = Color.White,
                                containerColor = Color(0xFF3B4252),
                                labelColor = Color(0xFFD8DEE9)
                            ),
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        )
                    }
                }

                // Opción de borrado seguro
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text(
                            "Eliminar originales tras verificar",
                            color = Color(0xFFECEFF4),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            "Solo se borran si la verificación Zstd / CRC-32 / SHA-1 es correcta.",
                            color = if (deleteOriginalAfterVerify) Color(0xFFEBCB8B) else Color(0xFF81A1C1),
                            fontSize = 10.sp
                        )
                    }
                    Switch(
                        checked = deleteOriginalAfterVerify,
                        onCheckedChange = { deleteOriginalAfterVerify = it },
                        colors = SwitchDefaults.colors(checkedTrackColor = Color(0xFFEBCB8B)),
                        modifier = Modifier.testTag("rom_converter_delete_switch")
                    )
                }

                Button(
                    onClick = { runScan() },
                    enabled = !isScanning,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF88C0D0)),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("rom_converter_scan_button")
                ) {
                    if (isScanning) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = Color(0xFF2E3440),
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Escaneando carpetas...", color = Color(0xFF2E3440), fontWeight = FontWeight.Bold)
                    } else {
                        Icon(Icons.Default.Refresh, contentDescription = null, tint = Color(0xFF2E3440), modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Escanear ROMs convertibles", color = Color(0xFF2E3440), fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // =====================================================================
        // LISTAS MULTIDISCO .M3U
        // =====================================================================
        if (m3uGroups.isNotEmpty()) {
            val missingGroups = m3uGroups.filter { !it.alreadyExists }
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF282C37)),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, Color(0xFFB48EAD).copy(alpha = 0.6f)),
                modifier = Modifier.fillMaxWidth().testTag("rom_converter_m3u_card")
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.PlaylistPlay, contentDescription = null, tint = Color(0xFFB48EAD), modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            "Juegos Multidisco Detectados (${m3uGroups.size})",
                            color = Color(0xFFECEFF4),
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                    }
                    m3uGroups.take(6).forEach { grp ->
                        Text(
                            text = "• ${grp.baseTitle} (${grp.discFiles.size} discos)${if (grp.alreadyExists) " · M3U ya existe" else ""}",
                            color = if (grp.alreadyExists) Color(0xFFA3BE8C) else Color(0xFFD8DEE9),
                            fontSize = 11.sp
                        )
                    }
                    if (m3uGroups.size > 6) {
                        Text("...y ${m3uGroups.size - 6} grupo(s) más.", color = Color(0xFF81A1C1), fontSize = 10.sp)
                    }
                    Button(
                        onClick = {
                            val toGenerate = missingGroups.ifEmpty { m3uGroups }
                            launchWithNotificationPermission {
                                val started = RomConversionService.startConversionBatch(
                                    context = context,
                                    title = "Generando listas M3U",
                                    badge = "M3U",
                                    m3uGroups = toGenerate,
                                    deleteOriginalAfterVerify = false
                                )
                                if (!started) {
                                    Toast.makeText(context, "Ya hay una conversión en marcha.", Toast.LENGTH_SHORT).show()
                                }
                            }
                        },
                        enabled = !convState.isActive,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFB48EAD)),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("rom_converter_generate_m3u_button")
                    ) {
                        Text(
                            if (missingGroups.isNotEmpty()) "Generar ${missingGroups.size} lista(s) .m3u nuevas"
                            else "Regenerar ${m3uGroups.size} lista(s) .m3u",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }

        // =====================================================================
        // LISTA DE ARCHIVOS DETECTADOS
        // =====================================================================
        if (hasScanned) {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF282C37)),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, Color(0xFF4C566A)),
                modifier = Modifier.fillMaxWidth().testTag("rom_converter_candidates_card")
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (candidates.isEmpty()) {
                        Text(
                            "No se encontraron archivos sin comprimir pendientes en ${selectedOption.displayName}.",
                            color = Color(0xFFD8DEE9),
                            fontSize = 12.sp
                        )
                    } else {
                        val selectedList = candidates.filter { it.id in selectedIds }
                        val totalBytes = selectedList.sumOf { it.sizeBytes }
                        val estSaved = RomConverterScanner.buildEstimatedSavings(selectedList)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "2. Archivos encontrados (${candidates.size})",
                                    color = Color(0xFFECEFF4),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                )
                                Text(
                                    "Seleccionados: ${selectedList.size} (${formatRomBytes(totalBytes)}) · Ahorro est.: ~${formatRomBytes(estSaved)}",
                                    color = Color(0xFFA3BE8C),
                                    fontSize = 10.5.sp
                                )
                            }
                            OutlinedButton(
                                onClick = {
                                    selectedIds = if (selectedIds.size == candidates.size) emptySet()
                                    else candidates.map { it.id }.toSet()
                                },
                                shape = RoundedCornerShape(6.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                            ) {
                                Text(
                                    if (selectedIds.size == candidates.size) "Ninguno" else "Todos",
                                    fontSize = 11.sp,
                                    color = Color(0xFF88C0D0)
                                )
                            }
                        }

                        Button(
                            onClick = {
                                val badge = selectedList.map { it.targetFormat.badge }.distinct().singleOrNull() ?: "LOTE"
                                launchWithNotificationPermission {
                                    val started = RomConversionService.startConversionBatch(
                                        context = context,
                                        title = "Convirtiendo ROMs",
                                        badge = badge,
                                        candidates = selectedList,
                                        deleteOriginalAfterVerify = deleteOriginalAfterVerify,
                                        zipLevel = compressionLevel
                                    )
                                    if (!started) {
                                        Toast.makeText(context, "Ya hay una conversión en marcha.", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            },
                            enabled = selectedList.isNotEmpty() && !convState.isActive,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFFA3BE8C),
                                contentColor = Color(0xFF2E3440),
                                disabledContainerColor = Color(0xFF3B4252),
                                disabledContentColor = Color(0xFFB8C2D4)
                            ),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("rom_converter_start_batch_button")
                        ) {
                            Icon(Icons.Default.Compress, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                "Convertir seleccionados (${selectedList.size})",
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.5.sp
                            )
                        }

                        HorizontalDivider(color = Color(0xFF3B4252), thickness = 0.5.dp)

                        candidates.take(60).forEach { item ->
                            val isChecked = item.id in selectedIds
                            Surface(
                                color = Color(0xFF1E222A),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            selectedIds = if (isChecked) selectedIds - item.id else selectedIds + item.id
                                        }
                                        .padding(horizontal = 6.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Checkbox(
                                        checked = isChecked,
                                        onCheckedChange = { checked ->
                                            selectedIds = if (checked) selectedIds + item.id else selectedIds - item.id
                                        },
                                        colors = CheckboxDefaults.colors(checkedColor = Color(0xFFA3BE8C))
                                    )
                                    Column(modifier = Modifier.weight(1f).padding(end = 6.dp)) {
                                        Text(
                                            text = item.sourceFile.name,
                                            color = Color(0xFFECEFF4),
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${item.systemEmoji} ${item.systemDisplayName} · ${formatRomBytes(item.sizeBytes)} · ${item.description}",
                                            color = Color(0xFF81A1C1),
                                            fontSize = 9.5.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    val badgeColor = if (item.targetFormat == ConversionTargetFormat.RVZ) {
                                        Color(0xFFB48EAD)
                                    } else {
                                        Color(0xFF88C0D0)
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            launchWithNotificationPermission {
                                                RomConversionService.startConversionBatch(
                                                    context = context,
                                                    title = "Convirtiendo ${item.targetFormat.badge}",
                                                    badge = item.targetFormat.badge,
                                                    candidates = listOf(item),
                                                    deleteOriginalAfterVerify = deleteOriginalAfterVerify,
                                                    zipLevel = compressionLevel
                                                )
                                            }
                                        },
                                        enabled = !convState.isActive,
                                        shape = RoundedCornerShape(6.dp),
                                        border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.7f)),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                    ) {
                                        Text(item.targetFormat.badge, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = badgeColor)
                                    }
                                }
                            }
                        }
                        if (candidates.size > 60) {
                            Text(
                                "Mostrando 60 de ${candidates.size} archivos. Pulsa 'Convertir seleccionados' para procesar el lote completo.",
                                color = Color(0xFF81A1C1),
                                fontSize = 10.sp
                            )
                        }
                    }
                }
            }
        }

        // =====================================================================
        // ÚLTIMO RESULTADO
        // =====================================================================
        if (convState.results.isNotEmpty() && !convState.isActive) {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF282C37)),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, Color(0xFF4C566A)),
                modifier = Modifier.fillMaxWidth().testTag("rom_converter_results_card")
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        "Último resumen: ${convState.summaryMessage}",
                        color = Color(0xFFECEFF4),
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                    convState.results.takeLast(8).forEach { r ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                if (r.success) Icons.Default.CheckCircle else Icons.Default.ErrorOutline,
                                contentDescription = null,
                                tint = if (r.success) Color(0xFFA3BE8C) else Color(0xFFBF616A),
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "${r.outputName.ifBlank { r.sourceName }} — ${r.message}${if (r.deletedOriginal) " · original borrado" else ""}",
                                color = Color(0xFFD8DEE9),
                                fontSize = 10.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}
