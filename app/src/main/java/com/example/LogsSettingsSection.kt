package com.example

import android.content.Context
import android.content.res.Configuration
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.io.File
import java.util.Locale

private fun formatLogFileSize(bytes: Long): String {
    return when {
        bytes < 1024L -> "$bytes B"
        bytes < 1024L * 1024L -> String.format(Locale.US, "%.1f KB", bytes / 1024f)
        else -> String.format(Locale.US, "%.2f MB", bytes / (1024f * 1024f))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LogsSettingsSection(
    context: Context,
    state: EmulatorState,
    getNativeLogs: () -> String,
    onClearLogs: () -> Unit,
    modifier: Modifier = Modifier
) {
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

    var searchQuery by remember { mutableStateOf("") }
    var selectedFilterTag by remember { mutableStateOf("TODOS") }
    var autoScrollToEnd by remember { mutableStateOf(true) }
    var wrapLines by remember { mutableStateOf(true) }
    var refreshTick by remember { mutableStateOf(0) }
    var showDailyFilesDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        while (true) {
            kotlinx.coroutines.delay(1000)
            refreshTick++
        }
    }

    val todayLogFile = remember(refreshTick) { TelemetryLogger.getTodayLogFile(context) }
    val logsDirDisplay = remember(refreshTick) { TelemetryLogger.getLogsDirectoryDisplayPath(context) }
    val todayLogSize = remember(refreshTick, todayLogFile) {
        if (todayLogFile.exists()) formatLogFileSize(todayLogFile.length()) else "0 B"
    }

    val rawLogs = remember(refreshTick) {
        val crash = TelemetryLogger.getLastCrashReport()?.trim()
        val fLogs = TelemetryLogger.getLogQueue().joinToString("\n")
        val nLogs = getNativeLogs()
        buildString {
            if (!crash.isNullOrBlank()) {
                appendLine("--- [⚠️ REPORTE DE CRASH DE LA SESIÓN PREVIA] ---")
                appendLine(crash)
                appendLine("-------------------------------------------------")
            }
            if (fLogs.isNotEmpty()) appendLine(fLogs)
            if (nLogs.isNotBlank()) append(nLogs)
        }.trimEnd()
    }
    val logLines = remember(rawLogs, searchQuery, selectedFilterTag) {
        val lines = rawLogs.lines()
        lines.filter { line ->
            if (line.isBlank()) return@filter false
            val matchesSearch = if (searchQuery.isBlank()) true else line.contains(searchQuery, ignoreCase = true)
            val upperLine = line.uppercase()
            val matchesTag = when (selectedFilterTag) {
                "TODOS" -> true
                "🏆 LOGROS" -> TelemetryLogger.isRaLogLine(line)
                "💾 BIOS" -> TelemetryLogger.isBiosLogLine(line)
                "🚀 GPU" -> upperLine.contains("GPU") || upperLine.contains("HW_RENDER") ||
                        upperLine.contains("GLES") || upperLine.contains("EGL") ||
                        upperLine.contains("OPENGL") || upperLine.contains("VULKAN") ||
                        upperLine.contains("VIDEO_CB")
                "SCRAPER", "🖼️ SCRAPER" -> upperLine.contains("SCRAPER") || upperLine.contains("SCRAPE") ||
                        upperLine.contains("BOXART") || upperLine.contains("WHEEL") ||
                        upperLine.contains("BEZEL") || upperLine.contains("DESC") ||
                        upperLine.contains("VIDEO") || upperLine.contains("MEDIA") ||
                        upperLine.contains("DOWNLOAD") || upperLine.contains("REPO_TREE") ||
                        upperLine.contains("CARÁTULA") || upperLine.contains("CARATULA") ||
                        upperLine.contains("MARQUEE") || upperLine.contains("DAN36") ||
                        upperLine.contains("THEBEZELPROJECT") || upperLine.contains("SEARCH") ||
                        upperLine.contains("WIKI") || upperLine.contains("GOOGLE") ||
                        upperLine.contains("PNG_CONVERT") || upperLine.contains("GAMELIST") ||
                        upperLine.contains("TIMEOUT") || upperLine.contains("ASSETS DB") ||
                        upperLine.contains("HTTP 40") || upperLine.contains("HTTP 50") ||
                        upperLine.contains("SYMLINK") || upperLine.contains("WAKELOCK") ||
                        upperLine.contains("NO-INTRO")
                "SEARCH" -> upperLine.contains("[SEARCH]") || upperLine.contains("BUSC") ||
                        upperLine.contains("QUERY") || upperLine.contains("🎯")
                "LIBRETRO" -> (upperLine.contains("[LIBRETRO]") || upperLine.contains("[CORE]") ||
                        upperLine.contains("[INIT]") || upperLine.contains("[PALETTE]") ||
                        upperLine.contains("[CLOCK]") || upperLine.contains("[AUDIO]") ||
                        upperLine.contains("[INPUT]") || upperLine.contains("[SAVESTATE]")) &&
                        !upperLine.contains("[WHEEL]") && !upperLine.contains("[BEZEL]")
                "ERROR" -> upperLine.contains("[ERROR]") || upperLine.contains("[WARN]") ||
                        upperLine.contains("CRASH") || upperLine.contains("EXCEPTION") ||
                        upperLine.contains("FALLO") || upperLine.contains("❌") || upperLine.contains("⚠️")
                "SISTEMA" -> upperLine.contains("[SYSTEM]") || upperLine.contains("[SISTEMA]") ||
                        upperLine.contains("[SAF]") || upperLine.contains("[LOGS]") ||
                        upperLine.contains("[STORAGE]") || upperLine.contains("[SETTINGS]") ||
                        upperLine.contains("[BLUETOOTH]")
                else -> true
            }
            matchesSearch && matchesTag
        }
    }

    val verticalScroll = rememberScrollState()
    val horizontalScroll = rememberScrollState()

    LaunchedEffect(logLines.size, autoScrollToEnd) {
        if (autoScrollToEnd && logLines.isNotEmpty()) {
            verticalScroll.scrollTo(verticalScroll.maxValue)
        }
    }

    // Composable: Actions Card (Header + Daily .log badge + Copy, Share .log, Files, Clear screen)
    val actionsCard = @Composable {
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF282C37)),
            shape = RoundedCornerShape(10.dp)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.BugReport,
                            contentDescription = null,
                            tint = Color(0xFF88C0D0),
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Column {
                            Text(
                                "Registros de Telemetría",
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFECEFF4),
                                fontSize = 12.sp
                            )
                            Text(
                                "Núcleo: ${state.coreInfo.name} (${state.coreInfo.version})",
                                fontSize = 9.5.sp,
                                color = Color(0xFFA3BE8C),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    IconButton(
                        onClick = { refreshTick++ },
                        modifier = Modifier.size(28.dp).testTag("btn_logs_refresh")
                    ) {
                        Icon(
                            Icons.Default.Refresh,
                            contentDescription = "Refrescar logs",
                            tint = Color(0xFF88C0D0),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                // Active daily .log file indicator
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = Color(0xFF1E222A),
                    border = BorderStroke(0.5.dp, Color(0xFF3B4252)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Default.Description,
                                contentDescription = null,
                                tint = Color(0xFFEBCB8B),
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = "$logsDirDisplay/${todayLogFile.name} • $todayLogSize",
                                fontSize = 9.5.sp,
                                fontFamily = FontFamily.Monospace,
                                color = Color(0xFFD8DEE9),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Auto-guardado",
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFA3BE8C)
                        )
                    }
                }

                HorizontalDivider(color = Color(0xFF3B4252), thickness = 0.5.dp)

                // Action Buttons: Copiar, Compartir .log, Archivos, Limpiar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Button(
                        onClick = {
                            TelemetryLogger.copyToClipboard(context, getNativeLogs())
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF5E81AC)),
                        shape = RoundedCornerShape(6.dp),
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp),
                        modifier = Modifier.weight(1f).height(28.dp).testTag("btn_logs_copy")
                    ) {
                        Icon(Icons.Default.ContentCopy, contentDescription = null, tint = Color.White, modifier = Modifier.size(12.dp))
                        Spacer(modifier = Modifier.width(3.dp))
                        Text("Copiar", fontSize = 9.sp, color = Color.White, fontWeight = FontWeight.Bold, maxLines = 1)
                    }

                    Button(
                        onClick = {
                            TelemetryLogger.shareDailyLogFile(context, logFile = null, nativeLogs = getNativeLogs())
                            refreshTick++
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF88C0D0)),
                        shape = RoundedCornerShape(6.dp),
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp),
                        modifier = Modifier.weight(1.1f).height(28.dp).testTag("btn_logs_share_file")
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, tint = Color(0xFF1E222A), modifier = Modifier.size(12.dp))
                        Spacer(modifier = Modifier.width(3.dp))
                        Text("Hoy .log", fontSize = 9.sp, color = Color(0xFF1E222A), fontWeight = FontWeight.Bold, maxLines = 1)
                    }

                    Button(
                        onClick = { showDailyFilesDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4C566A)),
                        shape = RoundedCornerShape(6.dp),
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp),
                        modifier = Modifier.weight(1f).height(28.dp).testTag("btn_logs_daily_files")
                    ) {
                        Icon(Icons.Default.FolderOpen, contentDescription = null, tint = Color(0xFFEBCB8B), modifier = Modifier.size(12.dp))
                        Spacer(modifier = Modifier.width(3.dp))
                        Text("Logs", fontSize = 9.sp, color = Color(0xFFECEFF4), fontWeight = FontWeight.Bold, maxLines = 1)
                    }

                    Button(
                        onClick = {
                            onClearLogs()
                            refreshTick++
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFBF616A)),
                        shape = RoundedCornerShape(6.dp),
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp),
                        modifier = Modifier.weight(1f).height(28.dp).testTag("btn_logs_clear_screen")
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = null, tint = Color.White, modifier = Modifier.size(12.dp))
                        Spacer(modifier = Modifier.width(3.dp))
                        Text("Limpiar", fontSize = 9.sp, color = Color.White, fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                }
            }
        }
    }

    // Composable: Search & Filter Card
    val searchAndFiltersCard = @Composable {
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF282C37)),
            shape = RoundedCornerShape(10.dp)
        ) {
            Column(modifier = Modifier.padding(6.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                // Search Input
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Buscar en registros...", fontSize = 11.sp, color = Color(0xFF4C566A)) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = Color(0xFF88C0D0), modifier = Modifier.size(15.dp)) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }, modifier = Modifier.size(20.dp)) {
                                Icon(Icons.Default.Clear, contentDescription = "Borrar", tint = Color(0xFFD8DEE9), modifier = Modifier.size(13.dp))
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth().testTag("input_logs_search"),
                    textStyle = androidx.compose.ui.text.TextStyle(fontSize = 11.5.sp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = Color(0xFF1E222A),
                        unfocusedContainerColor = Color(0xFF1E222A),
                        focusedBorderColor = Color(0xFF88C0D0),
                        unfocusedBorderColor = Color(0xFF3B4252),
                        focusedTextColor = Color(0xFFECEFF4),
                        unfocusedTextColor = Color(0xFFECEFF4)
                    ),
                    singleLine = true,
                    shape = RoundedCornerShape(6.dp)
                )

                // Category & Option Chips (includes dedicated BIOS & Logros tabs while keeping all in TODOS)
                val filterCategories = listOf("TODOS", "🏆 LOGROS", "💾 BIOS", "🖼️ SCRAPER", "🚀 GPU", "SEARCH", "LIBRETRO", "ERROR", "SISTEMA")
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    filterCategories.forEach { tag ->
                        val isSelected = selectedFilterTag == tag
                        val selectedColor = when (tag) {
                            "🏆 LOGROS" -> Color(0xFFD08770)
                            "💾 BIOS" -> Color(0xFFB48EAD)
                            else -> Color(0xFF5E81AC)
                        }
                        FilterChip(
                            selected = isSelected,
                            onClick = { selectedFilterTag = tag },
                            label = { Text(tag, fontSize = 9.sp, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = selectedColor,
                                selectedLabelColor = Color.White,
                                containerColor = Color(0xFF2E3440),
                                labelColor = Color(0xFFD8DEE9)
                            ),
                            modifier = Modifier.height(24.dp).testTag("chip_logs_${tag.lowercase().replace(" ", "_")}")
                        )
                    }

                    FilterChip(
                        selected = autoScrollToEnd,
                        onClick = { autoScrollToEnd = !autoScrollToEnd },
                        label = { Text("Auto-Scroll", fontSize = 9.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Color(0xFFA3BE8C),
                            selectedLabelColor = Color(0xFF1E222A),
                            containerColor = Color(0xFF2E3440),
                            labelColor = Color(0xFFD8DEE9)
                        ),
                        modifier = Modifier.height(24.dp)
                    )

                    FilterChip(
                        selected = wrapLines,
                        onClick = { wrapLines = !wrapLines },
                        label = { Text(if (wrapLines) "Ajustar Líneas ✓" else "Línea Continua", fontSize = 9.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Color(0xFF88C0D0),
                            selectedLabelColor = Color(0xFF1E222A),
                            containerColor = Color(0xFF2E3440),
                            labelColor = Color(0xFFD8DEE9)
                        ),
                        modifier = Modifier.height(24.dp)
                    )
                }
            }
        }
    }

    // Composable: Terminal Log View
    val terminalLogView = @Composable { fillMod: Modifier ->
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = Color(0xFF1E222A),
            border = BorderStroke(1.dp, Color(0xFF2E3440)),
            modifier = fillMod
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Top status bar of console
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF242933))
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = RoundedCornerShape(3.dp),
                            color = Color(0xFFA3BE8C),
                            modifier = Modifier.size(6.dp)
                        ) {}
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Terminal • ${logLines.size} eventos",
                            fontSize = 10.5.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFECEFF4)
                        )
                    }

                    if (selectedFilterTag != "TODOS" || searchQuery.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = Color(0xFF5E81AC).copy(alpha = 0.25f),
                            border = BorderStroke(0.5.dp, Color(0xFF88C0D0).copy(alpha = 0.6f))
                        ) {
                            Text(
                                text = if (searchQuery.isNotBlank()) "$selectedFilterTag • \"$searchQuery\"" else selectedFilterTag,
                                fontSize = 9.sp,
                                fontFamily = FontFamily.Monospace,
                                color = Color(0xFF88C0D0),
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                HorizontalDivider(color = Color(0xFF2E3440), thickness = 0.5.dp)

                // Log content
                SelectionContainer(modifier = Modifier.fillMaxSize().weight(1f)) {
                    val scrollModifier = if (wrapLines) {
                        Modifier
                            .fillMaxSize()
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                            .verticalScroll(verticalScroll)
                    } else {
                        Modifier
                            .fillMaxSize()
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                            .verticalScroll(verticalScroll)
                            .horizontalScroll(horizontalScroll)
                    }

                    Column(modifier = scrollModifier) {
                        if (logLines.isEmpty() || (logLines.size == 1 && logLines[0].isBlank())) {
                            Text(
                                text = when (selectedFilterTag) {
                                    "🏆 LOGROS" -> "No hay eventos de RetroAchievements en pantalla todavía. Al iniciar un juego o ganar logros aparecerán aquí."
                                    "💾 BIOS" -> "No hay mensajes de BIOS en pantalla todavía. Al cargar un juego o gestionar BIOS aparecerán aquí y en TODOS."
                                    else -> "No hay registros en pantalla que coincidan con el filtro actual. El archivo ${todayLogFile.name} sigue guardándose en $logsDirDisplay."
                                },
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp,
                                color = Color(0xFF6B778D),
                                modifier = Modifier.padding(12.dp)
                            )
                        } else {
                            logLines.forEach { line ->
                                val lineColor = when {
                                    line.contains("[ERROR]", ignoreCase = true) || line.contains("FALLO", ignoreCase = true) || line.contains("❌") -> Color(0xFFBF616A)
                                    TelemetryLogger.isRaLogLine(line) -> Color(0xFFEBCB8B)
                                    TelemetryLogger.isBiosLogLine(line) -> Color(0xFFB48EAD)
                                    line.contains("[SUCCESS]", ignoreCase = true) || line.contains("✓") -> Color(0xFFA3BE8C)
                                    line.contains("[SCRAPER]", ignoreCase = true) || line.contains("[BOXART", ignoreCase = true) || line.contains("[BEZEL", ignoreCase = true) -> Color(0xFF88C0D0)
                                    line.contains("[SEARCH]", ignoreCase = true) || line.contains("🎯") -> Color(0xFF81A1C1)
                                    line.contains("[WARN]", ignoreCase = true) || line.contains("⚠️") -> Color(0xFFEBCB8B)
                                    line.contains("===") -> Color(0xFFD08770)
                                    else -> Color(0xFFD8DEE9)
                                }
                                Text(
                                    text = line,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 10.sp,
                                    color = lineColor,
                                    softWrap = wrapLines,
                                    lineHeight = 14.sp,
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 1.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDailyFilesDialog) {
        val dailyFiles = remember(refreshTick, showDailyFilesDialog) {
            TelemetryLogger.appendNativeLogsToDailyFile(getNativeLogs())
            TelemetryLogger.flushPendingLogsToDiskSync()
            TelemetryLogger.listDailyLogFiles(context)
        }
        AlertDialog(
            onDismissRequest = { showDailyFilesDialog = false },
            containerColor = Color(0xFF2E3440),
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.FolderOpen, contentDescription = null, tint = Color(0xFFEBCB8B))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Archivos diarios (.log)", color = Color(0xFFECEFF4), fontWeight = FontWeight.Bold, fontSize = 16.sp)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Carpeta: $logsDirDisplay\nCada día se crea un archivo nuevo y nunca se borra al limpiar la pantalla.",
                        fontSize = 11.5.sp,
                        color = Color(0xFFD8DEE9)
                    )
                    if (dailyFiles.isEmpty()) {
                        Text(
                            text = "Aún no hay archivos .log guardados.",
                            fontSize = 12.sp,
                            color = Color(0xFF81A1C1)
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 280.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            items(dailyFiles, key = { it.absolutePath }) { file: File ->
                                val isToday = file.name == todayLogFile.name
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = Color(0xFF242933),
                                    border = BorderStroke(
                                        1.dp,
                                        if (isToday) Color(0xFF88C0D0) else Color(0xFF3B4252)
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = if (isToday) "${file.name} (Hoy)" else file.name,
                                                fontSize = 12.sp,
                                                fontFamily = FontFamily.Monospace,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isToday) Color(0xFF88C0D0) else Color(0xFFECEFF4),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = formatLogFileSize(file.length()),
                                                fontSize = 10.5.sp,
                                                color = Color(0xFFA3BE8C)
                                            )
                                        }
                                        Button(
                                            onClick = {
                                                TelemetryLogger.shareDailyLogFile(
                                                    context = context,
                                                    logFile = file,
                                                    nativeLogs = if (isToday) getNativeLogs() else null
                                                )
                                            },
                                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF88C0D0)),
                                            shape = RoundedCornerShape(6.dp),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                            modifier = Modifier.height(32.dp).testTag("btn_share_log_${file.name}")
                                        ) {
                                            Icon(Icons.Default.Share, contentDescription = "Compartir ${file.name}", tint = Color(0xFF1E222A), modifier = Modifier.size(14.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Compartir", fontSize = 11.sp, color = Color(0xFF1E222A), fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showDailyFilesDialog = false }) {
                    Text("Cerrar", color = Color(0xFF88C0D0), fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    if (isLandscape) {
        Row(
            modifier = modifier
                .fillMaxSize()
                .padding(bottom = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column(
                modifier = Modifier
                    .width(260.dp)
                    .fillMaxHeight()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                actionsCard()
                searchAndFiltersCard()
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            ) {
                terminalLogView(Modifier.fillMaxSize())
            }
        }
    } else {
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            actionsCard()
            searchAndFiltersCard()
            terminalLogView(Modifier.fillMaxWidth().weight(1f))
        }
    }
}
