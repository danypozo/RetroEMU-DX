package com.example

import android.content.Context
import android.content.res.Configuration
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.ManagedActivityResultLauncher
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun ScraperSummaryDialog(
    summaryList: List<SystemScrapeSummary>,
    onDismiss: () -> Unit
) {
    val config = LocalConfiguration.current
    val isLandscape = config.orientation == Configuration.ORIENTATION_LANDSCAPE ||
        config.screenWidthDp > config.screenHeightDp
    val maxSummaryHeight = (config.screenHeightDp * 0.54f).dp.coerceIn(150.dp, 380.dp)

    AlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
        modifier = Modifier
            .fillMaxWidth(if (isLandscape) 0.84f else 0.94f)
            .widthIn(max = 600.dp),
        containerColor = Color(0xFF2E3440),
        titleContentColor = Color(0xFFECEFF4),
        textContentColor = Color(0xFFD8DEE9),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("📊 Resumen de Scraper por Sistema", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = Color(0xFF88C0D0))
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = maxSummaryHeight)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (summaryList.isEmpty()) {
                    Text("No se procesaron datos.", fontSize = 12.sp)
                } else {
                    summaryList.forEach { summary ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color(0xFF232831),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(summary.systemName, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color(0xFF81A1C1))
                                    val isAllDone = summary.completedGames == summary.totalGames
                                    Text(
                                        "${summary.completedGames} / ${summary.totalGames} completos",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp,
                                        color = if (isAllDone) Color(0xFFA3BE8C) else Color(0xFFEBCB8B)
                                    )
                                }

                                if (summary.missingGames.isEmpty()) {
                                    Text("🟢 ¡Todos los juegos tienen sus medias completas!", fontSize = 10.sp, color = Color(0xFFA3BE8C))
                                } else {
                                    Text("🔴 Juegos con medias pendientes (${summary.missingGames.size}):", fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = Color(0xFFBF616A))
                                    summary.missingGames.forEach { missing ->
                                        Text(
                                            "• ${missing.gameTitle} (${missing.missingItems.joinToString(", ")})",
                                            fontSize = 9.5.sp,
                                            color = Color(0xFFD8DEE9)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF88C0D0)),
                shape = RoundedCornerShape(6.dp)
            ) {
                Text("Entendido", color = Color(0xFF2E3440), fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }
        }
    )
}

@Composable
fun LogosDownloadProgressDialog(
    state: EmulatorState
) {
    if (state.isDownloadingLogos) {
        val config = LocalConfiguration.current
        val isLandscape = config.orientation == Configuration.ORIENTATION_LANDSCAPE ||
            config.screenWidthDp > config.screenHeightDp
        AlertDialog(
            onDismissRequest = { },
            properties = DialogProperties(usePlatformDefaultWidth = false),
            modifier = Modifier
                .fillMaxWidth(if (isLandscape) 0.72f else 0.92f)
                .widthIn(max = 520.dp),
            containerColor = Color(0xFF2E3440),
            titleContentColor = Color(0xFFECEFF4),
            textContentColor = Color(0xFFD8DEE9),
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = Color(0xFF88C0D0),
                        strokeWidth = 2.5.dp
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Sincronizando Logos y Fondos",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = Color(0xFF88C0D0)
                    )
                }
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Descargando y extrayendo colección de logotipos y fondos retro desde GitHub...",
                        fontSize = 12.sp,
                        color = Color(0xFFD8DEE9)
                    )
                    LinearProgressIndicator(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp),
                        color = Color(0xFF88C0D0),
                        trackColor = Color(0xFF3B4252)
                    )
                    state.logoDownloadCurrentFile?.let { fileName ->
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = Color(0xFF232831),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Download,
                                    contentDescription = null,
                                    tint = Color(0xFF88C0D0),
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = fileName,
                                    fontSize = 11.sp,
                                    color = Color(0xFFECEFF4),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                    state.logoDownloadProgress?.let { prog ->
                        Text(
                            text = prog,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFA3BE8C)
                        )
                    }
                }
            },
            confirmButton = {}
        )
    }
}

@Composable
fun SystemSaveLocationRow(
    title: String,
    customUri: Uri?,
    defaultLabel: String = "✓ Por defecto (o Global)",
    onReset: () -> Unit,
    onPick: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFECEFF4),
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (customUri != null) {
                    Text(
                        text = "✓ Personalizada: ${SystemPathResolver.formatUriForDisplay(customUri)}",
                        color = Color(0xFFA3BE8C),
                        fontSize = 10.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                } else {
                    Text(
                        text = defaultLabel,
                        color = Color(0xFFD8DEE9),
                        fontSize = 10.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                if (customUri != null) {
                    OutlinedButton(
                        onClick = onReset,
                        shape = RoundedCornerShape(6.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                        modifier = Modifier.height(28.dp)
                    ) {
                        Text("Restablecer", fontSize = 10.sp, color = Color(0xFFBF616A), maxLines = 1, softWrap = false)
                    }
                }
                Button(
                    onClick = onPick,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF5E81AC)),
                    shape = RoundedCornerShape(6.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier.height(28.dp)
                ) {
                    Text("Elegir", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White, maxLines = 1, softWrap = false)
                }
            }
        }
    }
}

@Composable
fun SavesLocationSettingsSection(
    state: EmulatorState,
    onSelectCustomSavesFolder: (String, Uri?) -> Unit,
    globalSavesFolderPickerLauncher: ManagedActivityResultLauncher<Uri?, Uri?>,
    nesSavesFolderPickerLauncher: ManagedActivityResultLauncher<Uri?, Uri?>,
    gbaSavesFolderPickerLauncher: ManagedActivityResultLauncher<Uri?, Uri?>,
    gbSavesFolderPickerLauncher: ManagedActivityResultLauncher<Uri?, Uri?>,
    gbcSavesFolderPickerLauncher: ManagedActivityResultLauncher<Uri?, Uri?>,
    snesSavesFolderPickerLauncher: ManagedActivityResultLauncher<Uri?, Uri?>,
    snesMsu1SavesFolderPickerLauncher: ManagedActivityResultLauncher<Uri?, Uri?>,
    satellaviewSavesFolderPickerLauncher: ManagedActivityResultLauncher<Uri?, Uri?>,
    sufamiSavesFolderPickerLauncher: ManagedActivityResultLauncher<Uri?, Uri?>,
    megadriveMsuSavesFolderPickerLauncher: ManagedActivityResultLauncher<Uri?, Uri?>,
    genesisSavesFolderPickerLauncher: ManagedActivityResultLauncher<Uri?, Uri?>,
    sg1000SavesFolderPickerLauncher: ManagedActivityResultLauncher<Uri?, Uri?>,
    smsSavesFolderPickerLauncher: ManagedActivityResultLauncher<Uri?, Uri?>,
    ggSavesFolderPickerLauncher: ManagedActivityResultLauncher<Uri?, Uri?>,
    sega32xSavesFolderPickerLauncher: ManagedActivityResultLauncher<Uri?, Uri?>,
    pceSavesFolderPickerLauncher: ManagedActivityResultLauncher<Uri?, Uri?>,
    pceCdSavesFolderPickerLauncher: ManagedActivityResultLauncher<Uri?, Uri?>,
    sgxSavesFolderPickerLauncher: ManagedActivityResultLauncher<Uri?, Uri?>,
    ngpSavesFolderPickerLauncher: ManagedActivityResultLauncher<Uri?, Uri?>,
    ngpcSavesFolderPickerLauncher: ManagedActivityResultLauncher<Uri?, Uri?>,
    wsSavesFolderPickerLauncher: ManagedActivityResultLauncher<Uri?, Uri?>,
    wscSavesFolderPickerLauncher: ManagedActivityResultLauncher<Uri?, Uri?>,
    atari2600SavesFolderPickerLauncher: ManagedActivityResultLauncher<Uri?, Uri?>,
    atari5200SavesFolderPickerLauncher: ManagedActivityResultLauncher<Uri?, Uri?>,
    atari7800SavesFolderPickerLauncher: ManagedActivityResultLauncher<Uri?, Uri?>,
    atariLynxSavesFolderPickerLauncher: ManagedActivityResultLauncher<Uri?, Uri?>,
    cps1SavesFolderPickerLauncher: ManagedActivityResultLauncher<Uri?, Uri?>,
    cps2SavesFolderPickerLauncher: ManagedActivityResultLauncher<Uri?, Uri?>,
    cps3SavesFolderPickerLauncher: ManagedActivityResultLauncher<Uri?, Uri?>,
    n64SavesFolderPickerLauncher: ManagedActivityResultLauncher<Uri?, Uri?>,
    psxSavesFolderPickerLauncher: ManagedActivityResultLauncher<Uri?, Uri?>,
    saturnSavesFolderPickerLauncher: ManagedActivityResultLauncher<Uri?, Uri?>,
    segacdSavesFolderPickerLauncher: ManagedActivityResultLauncher<Uri?, Uri?>,
    dreamcastSavesFolderPickerLauncher: ManagedActivityResultLauncher<Uri?, Uri?>,
    ndsSavesFolderPickerLauncher: ManagedActivityResultLauncher<Uri?, Uri?>,
    n3dsSavesFolderPickerLauncher: ManagedActivityResultLauncher<Uri?, Uri?>,
    pspSavesFolderPickerLauncher: ManagedActivityResultLauncher<Uri?, Uri?>,
    neoGeoSavesFolderPickerLauncher: ManagedActivityResultLauncher<Uri?, Uri?>,
    neoGeoCdSavesFolderPickerLauncher: ManagedActivityResultLauncher<Uri?, Uri?>,
    naomiSavesFolderPickerLauncher: ManagedActivityResultLauncher<Uri?, Uri?>,
    naomi2SavesFolderPickerLauncher: ManagedActivityResultLauncher<Uri?, Uri?>,
    atomiswaveSavesFolderPickerLauncher: ManagedActivityResultLauncher<Uri?, Uri?>,
    gcSavesFolderPickerLauncher: ManagedActivityResultLauncher<Uri?, Uri?>,
    gchdSavesFolderPickerLauncher: ManagedActivityResultLauncher<Uri?, Uri?>,
    triforceSavesFolderPickerLauncher: ManagedActivityResultLauncher<Uri?, Uri?>,
    wiiSavesFolderPickerLauncher: ManagedActivityResultLauncher<Uri?, Uri?>
) {
    val context = LocalContext.current
    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFF2E3440)),
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, Color(0xFF88C0D0).copy(alpha = 0.5f))
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Save, contentDescription = null, tint = Color(0xFFA3BE8C), modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Ubicación de Partidas (.srm) y Savestates (.state)", fontWeight = FontWeight.Bold, color = Color(0xFFECEFF4), fontSize = 14.sp)
            }
            Text(
                "Por defecto, la app guarda todas las partidas de pila (.srm) y estados rápidos (.state) en Android/data/${context.packageName}/files/. Si tu dispositivo restringe el acceso o prefieres tener tus partidas sincronizadas en Tarjeta SD o carpeta personalizada, puedes definir una ruta SAF aquí.",
                fontSize = 11.sp,
                color = Color(0xFFD8DEE9)
            )
        }
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFF282C37)),
        shape = RoundedCornerShape(10.dp)
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SystemSaveLocationRow(
                title = "🌐 Ruta Global (Todos los Sistemas)",
                customUri = state.selectedGlobalSavesFolderUri,
                defaultLabel = "✓ Por defecto: Android/data/${context.packageName}/files/saves",
                onReset = { onSelectCustomSavesFolder("GLOBAL", null) },
                onPick = { globalSavesFolderPickerLauncher.launch(null) }
            )
            HorizontalDivider(color = Color(0xFF3B4252), thickness = 0.5.dp)

            SystemSaveLocationRow(
                title = "🔴 Nintendo NES (.nes)",
                customUri = state.selectedNesSavesFolderUri,
                onReset = { onSelectCustomSavesFolder("NES", null) },
                onPick = { nesSavesFolderPickerLauncher.launch(null) }
            )
            HorizontalDivider(color = Color(0xFF3B4252), thickness = 0.5.dp)

            SystemSaveLocationRow(
                title = "🟣 Game Boy Advance (.gba)",
                customUri = state.selectedGbaSavesFolderUri,
                onReset = { onSelectCustomSavesFolder("GBA", null) },
                onPick = { gbaSavesFolderPickerLauncher.launch(null) }
            )
            HorizontalDivider(color = Color(0xFF3B4252), thickness = 0.5.dp)

            SystemSaveLocationRow(
                title = "🎮 Game Boy (.gb)",
                customUri = state.selectedGbSavesFolderUri,
                onReset = { onSelectCustomSavesFolder("GB", null) },
                onPick = { gbSavesFolderPickerLauncher.launch(null) }
            )
            HorizontalDivider(color = Color(0xFF3B4252), thickness = 0.5.dp)

            SystemSaveLocationRow(
                title = "🌈 Game Boy Color (.gbc)",
                customUri = state.selectedGbcSavesFolderUri,
                onReset = { onSelectCustomSavesFolder("GBC", null) },
                onPick = { gbcSavesFolderPickerLauncher.launch(null) }
            )
            HorizontalDivider(color = Color(0xFF3B4252), thickness = 0.5.dp)

            SystemSaveLocationRow(
                title = "🕹️ Super Nintendo (.sfc / .smc)",
                customUri = state.selectedSnesSavesFolderUri,
                onReset = { onSelectCustomSavesFolder("SNES", null) },
                onPick = { snesSavesFolderPickerLauncher.launch(null) }
            )
            HorizontalDivider(color = Color(0xFF3B4252), thickness = 0.5.dp)

            SystemSaveLocationRow(
                title = "📀 SNES MSU-1 (.srm / .msu)",
                customUri = state.selectedSnesMsu1SavesFolderUri,
                onReset = { onSelectCustomSavesFolder("SNES_MSU1", null) },
                onPick = { snesMsu1SavesFolderPickerLauncher.launch(null) }
            )
            HorizontalDivider(color = Color(0xFF3B4252), thickness = 0.5.dp)

            SystemSaveLocationRow(
                title = "📡 Nintendo Satellaview (.bs / .sfc)",
                customUri = state.selectedSatellaviewSavesFolderUri,
                onReset = { onSelectCustomSavesFolder("SATELLAVIEW", null) },
                onPick = { satellaviewSavesFolderPickerLauncher.launch(null) }
            )
            HorizontalDivider(color = Color(0xFF3B4252), thickness = 0.5.dp)

            SystemSaveLocationRow(
                title = "🧩 Sufami Turbo (.st / .sfc)",
                customUri = state.selectedSufamiSavesFolderUri,
                onReset = { onSelectCustomSavesFolder("SUFAMI", null) },
                onPick = { sufamiSavesFolderPickerLauncher.launch(null) }
            )
            HorizontalDivider(color = Color(0xFF3B4252), thickness = 0.5.dp)

            SystemSaveLocationRow(
                title = "💿 Mega Drive MSU (.srm / .md)",
                customUri = state.selectedMegadriveMsuSavesFolderUri,
                onReset = { onSelectCustomSavesFolder("MEGADRIVE_MSU", null) },
                onPick = { megadriveMsuSavesFolderPickerLauncher.launch(null) }
            )
            HorizontalDivider(color = Color(0xFF3B4252), thickness = 0.5.dp)

            SystemSaveLocationRow(
                title = "🌀 Sega Mega Drive / Genesis (.srm)",
                customUri = state.selectedSegaGenesisSavesFolderUri,
                onReset = { onSelectCustomSavesFolder("GENESIS", null) },
                onPick = { genesisSavesFolderPickerLauncher.launch(null) }
            )
            HorizontalDivider(color = Color(0xFF3B4252), thickness = 0.5.dp)

            SystemSaveLocationRow(
                title = "🕹️ Sega SG-1000 (.sg)",
                customUri = state.selectedSegaSg1000SavesFolderUri,
                onReset = { onSelectCustomSavesFolder("SG1000", null) },
                onPick = { sg1000SavesFolderPickerLauncher.launch(null) }
            )
            HorizontalDivider(color = Color(0xFF3B4252), thickness = 0.5.dp)

            SystemSaveLocationRow(
                title = "📟 Sega Master System (.sms)",
                customUri = state.selectedSegaMasterSystemSavesFolderUri,
                onReset = { onSelectCustomSavesFolder("SMS", null) },
                onPick = { smsSavesFolderPickerLauncher.launch(null) }
            )
            HorizontalDivider(color = Color(0xFF3B4252), thickness = 0.5.dp)

            SystemSaveLocationRow(
                title = "📺 Sega Game Gear (.gg)",
                customUri = state.selectedSegaGameGearSavesFolderUri,
                onReset = { onSelectCustomSavesFolder("GG", null) },
                onPick = { ggSavesFolderPickerLauncher.launch(null) }
            )
            HorizontalDivider(color = Color(0xFF3B4252), thickness = 0.5.dp)

            SystemSaveLocationRow(
                title = "🌟 Sega 32X (.32x)",
                customUri = state.selectedSega32xSavesFolderUri,
                onReset = { onSelectCustomSavesFolder("32X", null) },
                onPick = { sega32xSavesFolderPickerLauncher.launch(null) }
            )
            HorizontalDivider(color = Color(0xFF3B4252), thickness = 0.5.dp)

            SystemSaveLocationRow(
                title = "⚡ PC Engine / TurboGrafx-16 (.pce)",
                customUri = state.selectedPceSavesFolderUri,
                onReset = { onSelectCustomSavesFolder("PCE", null) },
                onPick = { pceSavesFolderPickerLauncher.launch(null) }
            )
            HorizontalDivider(color = Color(0xFF3B4252), thickness = 0.5.dp)

            SystemSaveLocationRow(
                title = "💿 PC Engine CD / TurboGrafx-CD (.chd / .cue)",
                customUri = state.selectedPceCdSavesFolderUri,
                onReset = { onSelectCustomSavesFolder("PCECD", null) },
                onPick = { pceCdSavesFolderPickerLauncher.launch(null) }
            )
            HorizontalDivider(color = Color(0xFF3B4252), thickness = 0.5.dp)

            SystemSaveLocationRow(
                title = "🚀 PC Engine SuperGrafx (.sgx)",
                customUri = state.selectedSgxSavesFolderUri,
                onReset = { onSelectCustomSavesFolder("SGX", null) },
                onPick = { sgxSavesFolderPickerLauncher.launch(null) }
            )
            HorizontalDivider(color = Color(0xFF3B4252), thickness = 0.5.dp)

            SystemSaveLocationRow(
                title = "💙 Neo Geo Pocket (.ngp)",
                customUri = state.selectedNgpSavesFolderUri,
                onReset = { onSelectCustomSavesFolder("NGP", null) },
                onPick = { ngpSavesFolderPickerLauncher.launch(null) }
            )
            HorizontalDivider(color = Color(0xFF3B4252), thickness = 0.5.dp)

            SystemSaveLocationRow(
                title = "💎 Neo Geo Pocket Color (.ngc)",
                customUri = state.selectedNgpcSavesFolderUri,
                onReset = { onSelectCustomSavesFolder("NGPC", null) },
                onPick = { ngpcSavesFolderPickerLauncher.launch(null) }
            )
            HorizontalDivider(color = Color(0xFF3B4252), thickness = 0.5.dp)

            SystemSaveLocationRow(
                title = "🦢 Bandai WonderSwan (.ws)",
                customUri = state.selectedWsSavesFolderUri,
                onReset = { onSelectCustomSavesFolder("WS", null) },
                onPick = { wsSavesFolderPickerLauncher.launch(null) }
            )
            HorizontalDivider(color = Color(0xFF3B4252), thickness = 0.5.dp)

            SystemSaveLocationRow(
                title = "🌈 Bandai WonderSwan Color (.wsc)",
                customUri = state.selectedWscSavesFolderUri,
                onReset = { onSelectCustomSavesFolder("WSC", null) },
                onPick = { wscSavesFolderPickerLauncher.launch(null) }
            )
            HorizontalDivider(color = Color(0xFF3B4252), thickness = 0.5.dp)

            SystemSaveLocationRow(
                title = "🕹️ Atari 2600 (.a26)",
                customUri = state.selectedAtari2600SavesFolderUri,
                onReset = { onSelectCustomSavesFolder("ATARI2600", null) },
                onPick = { atari2600SavesFolderPickerLauncher.launch(null) }
            )
            HorizontalDivider(color = Color(0xFF3B4252), thickness = 0.5.dp)

            SystemSaveLocationRow(
                title = "🕹️ Atari 5200 (.a52)",
                customUri = state.selectedAtari5200SavesFolderUri,
                onReset = { onSelectCustomSavesFolder("ATARI5200", null) },
                onPick = { atari5200SavesFolderPickerLauncher.launch(null) }
            )
            HorizontalDivider(color = Color(0xFF3B4252), thickness = 0.5.dp)

            SystemSaveLocationRow(
                title = "🕹️ Atari 7800 (.a78)",
                customUri = state.selectedAtari7800SavesFolderUri,
                onReset = { onSelectCustomSavesFolder("ATARI7800", null) },
                onPick = { atari7800SavesFolderPickerLauncher.launch(null) }
            )
            HorizontalDivider(color = Color(0xFF3B4252), thickness = 0.5.dp)

            SystemSaveLocationRow(
                title = "🐱 Atari Lynx (.lnx)",
                customUri = state.selectedAtariLynxSavesFolderUri,
                onReset = { onSelectCustomSavesFolder("LYNX", null) },
                onPick = { atariLynxSavesFolderPickerLauncher.launch(null) }
            )
            HorizontalDivider(color = Color(0xFF3B4252), thickness = 0.5.dp)

            SystemSaveLocationRow(
                title = "🕹️ Capcom CPS1 (.srm)",
                customUri = state.selectedCps1SavesFolderUri,
                onReset = { onSelectCustomSavesFolder("CPS1", null) },
                onPick = { cps1SavesFolderPickerLauncher.launch(null) }
            )
            HorizontalDivider(color = Color(0xFF3B4252), thickness = 0.5.dp)

            SystemSaveLocationRow(
                title = "🎮 Capcom CPS2 (.srm)",
                customUri = state.selectedCps2SavesFolderUri,
                onReset = { onSelectCustomSavesFolder("CPS2", null) },
                onPick = { cps2SavesFolderPickerLauncher.launch(null) }
            )
            HorizontalDivider(color = Color(0xFF3B4252), thickness = 0.5.dp)

            SystemSaveLocationRow(
                title = "💿 Capcom CPS3 (.srm)",
                customUri = state.selectedCps3SavesFolderUri,
                onReset = { onSelectCustomSavesFolder("CPS3", null) },
                onPick = { cps3SavesFolderPickerLauncher.launch(null) }
            )
            HorizontalDivider(color = Color(0xFF3B4252), thickness = 0.5.dp)

            SystemSaveLocationRow(
                title = "🎮 Nintendo 64 (.srm / .fla / .mpk)",
                customUri = state.selectedN64SavesFolderUri,
                onReset = { onSelectCustomSavesFolder("N64", null) },
                onPick = { n64SavesFolderPickerLauncher.launch(null) }
            )
            HorizontalDivider(color = Color(0xFF3B4252), thickness = 0.5.dp)

            SystemSaveLocationRow(
                title = "🎮 Sony PlayStation (.srm / .mcr)",
                customUri = state.selectedPsxSavesFolderUri,
                onReset = { onSelectCustomSavesFolder("PSX", null) },
                onPick = { psxSavesFolderPickerLauncher.launch(null) }
            )
            HorizontalDivider(color = Color(0xFF3B4252), thickness = 0.5.dp)

            SystemSaveLocationRow(
                title = "🪐 Sega Saturn (.bkr / .srm)",
                customUri = state.selectedSaturnSavesFolderUri,
                onReset = { onSelectCustomSavesFolder("SATURN", null) },
                onPick = { saturnSavesFolderPickerLauncher.launch(null) }
            )
            HorizontalDivider(color = Color(0xFF3B4252), thickness = 0.5.dp)

            SystemSaveLocationRow(
                title = "💿 Sega CD / Mega CD (.srm / .brm)",
                customUri = state.selectedSegaCdSavesFolderUri,
                onReset = { onSelectCustomSavesFolder("SEGACD", null) },
                onPick = { segacdSavesFolderPickerLauncher.launch(null) }
            )
            HorizontalDivider(color = Color(0xFF3B4252), thickness = 0.5.dp)

            SystemSaveLocationRow(
                title = "🌀 Sega Dreamcast (.srm / .vmu)",
                customUri = state.selectedDreamcastSavesFolderUri,
                onReset = { onSelectCustomSavesFolder("DREAMCAST", null) },
                onPick = { dreamcastSavesFolderPickerLauncher.launch(null) }
            )
            HorizontalDivider(color = Color(0xFF3B4252), thickness = 0.5.dp)

            SystemSaveLocationRow(
                title = "📱 Nintendo DS (.dsv / .sav)",
                customUri = state.selectedNdsSavesFolderUri,
                onReset = { onSelectCustomSavesFolder("NDS", null) },
                onPick = { ndsSavesFolderPickerLauncher.launch(null) }
            )
            HorizontalDivider(color = Color(0xFF3B4252), thickness = 0.5.dp)

            SystemSaveLocationRow(
                title = "🕶️ Nintendo 3DS (.sav / SDMC)",
                customUri = state.selectedN3dsSavesFolderUri,
                onReset = { onSelectCustomSavesFolder("N3DS", null) },
                onPick = { n3dsSavesFolderPickerLauncher.launch(null) }
            )
            HorizontalDivider(color = Color(0xFF3B4252), thickness = 0.5.dp)

            SystemSaveLocationRow(
                title = "🎮 Sony PSP (SAVEDATA / .srm)",
                customUri = state.selectedPspSavesFolderUri,
                onReset = { onSelectCustomSavesFolder("PSP", null) },
                onPick = { pspSavesFolderPickerLauncher.launch(null) }
            )
            HorizontalDivider(color = Color(0xFF3B4252), thickness = 0.5.dp)

            SystemSaveLocationRow(
                title = "🕹️ SNK Neo Geo AES/MVS (.srm)",
                customUri = state.selectedNeoGeoSavesFolderUri,
                onReset = { onSelectCustomSavesFolder("NEOGEO", null) },
                onPick = { neoGeoSavesFolderPickerLauncher.launch(null) }
            )
            HorizontalDivider(color = Color(0xFF3B4252), thickness = 0.5.dp)

            SystemSaveLocationRow(
                title = "💿 SNK Neo Geo CD (.srm)",
                customUri = state.selectedNeoGeoCdSavesFolderUri,
                onReset = { onSelectCustomSavesFolder("NEOGEOCD", null) },
                onPick = { neoGeoCdSavesFolderPickerLauncher.launch(null) }
            )
            HorizontalDivider(color = Color(0xFF3B4252), thickness = 0.5.dp)

            SystemSaveLocationRow(
                title = "🕹️ Sega NAOMI (.nvmem / .srm)",
                customUri = state.selectedNaomiSavesFolderUri,
                onReset = { onSelectCustomSavesFolder("NAOMI", null) },
                onPick = { naomiSavesFolderPickerLauncher.launch(null) }
            )
            HorizontalDivider(color = Color(0xFF3B4252), thickness = 0.5.dp)

            SystemSaveLocationRow(
                title = "🕹️ Sega NAOMI 2 (.nvmem / .srm)",
                customUri = state.selectedNaomi2SavesFolderUri,
                onReset = { onSelectCustomSavesFolder("NAOMI2", null) },
                onPick = { naomi2SavesFolderPickerLauncher.launch(null) }
            )
            HorizontalDivider(color = Color(0xFF3B4252), thickness = 0.5.dp)

            SystemSaveLocationRow(
                title = "🕹️ Sammy Atomiswave (.nvmem / .srm)",
                customUri = state.selectedAtomiswaveSavesFolderUri,
                onReset = { onSelectCustomSavesFolder("ATOMISWAVE", null) },
                onPick = { atomiswaveSavesFolderPickerLauncher.launch(null) }
            )
            HorizontalDivider(color = Color(0xFF3B4252), thickness = 0.5.dp)

            SystemSaveLocationRow(
                title = "🧊 Nintendo GameCube (.gci / .raw)",
                customUri = state.selectedGcSavesFolderUri,
                onReset = { onSelectCustomSavesFolder("GC", null) },
                onPick = { gcSavesFolderPickerLauncher.launch(null) }
            )
            HorizontalDivider(color = Color(0xFF3B4252), thickness = 0.5.dp)

            SystemSaveLocationRow(
                title = "✨ Nintendo GameCube HD (.gci / .raw)",
                customUri = state.selectedGchdSavesFolderUri,
                onReset = { onSelectCustomSavesFolder("GCHD", null) },
                onPick = { gchdSavesFolderPickerLauncher.launch(null) }
            )
            HorizontalDivider(color = Color(0xFF3B4252), thickness = 0.5.dp)

            SystemSaveLocationRow(
                title = "🔱 Sega Triforce (.gci / .raw)",
                customUri = state.selectedTriforceSavesFolderUri,
                onReset = { onSelectCustomSavesFolder("TRIFORCE", null) },
                onPick = { triforceSavesFolderPickerLauncher.launch(null) }
            )
            HorizontalDivider(color = Color(0xFF3B4252), thickness = 0.5.dp)

            SystemSaveLocationRow(
                title = "🎮 Nintendo Wii (NAND / .bin)",
                customUri = state.selectedWiiSavesFolderUri,
                onReset = { onSelectCustomSavesFolder("WII", null) },
                onPick = { wiiSavesFolderPickerLauncher.launch(null) }
            )
        }
    }
}

@Composable
fun CloudSaveSyncSection(
    context: Context,
    state: EmulatorState
) {
    val coroutineScope = rememberCoroutineScope()
    var isProcessing by remember { mutableStateOf(false) }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        if (uri != null) {
            isProcessing = true
            coroutineScope.launch(Dispatchers.IO) {
                val report = CloudSaveManager.exportSavesToUri(context, uri)
                withContext(Dispatchers.Main) {
                    isProcessing = false
                    Toast.makeText(
                        context,
                        if (report.success) "📦 Partidas respaldadas con éxito en ZIP" else "❌ ${report.message.ifBlank { "Error al crear copia de partidas" }}",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            isProcessing = true
            coroutineScope.launch(Dispatchers.IO) {
                val report = CloudSaveManager.importSavesFromUri(context, uri)
                withContext(Dispatchers.Main) {
                    isProcessing = false
                    Toast.makeText(
                        context,
                        if (report.success) "📦 Partidas y estados restaurados correctamente" else "❌ ${report.message.ifBlank { "Error al restaurar el archivo ZIP" }}",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFF282C37)),
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, Color(0xFF88C0D0))
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.CloudUpload, contentDescription = null, tint = Color(0xFF88C0D0), modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text("📦 Respaldo de Partidas y Estados (ZIP)", fontWeight = FontWeight.Bold, color = Color(0xFFECEFF4), fontSize = 13.sp)
                    Text("Exporta o restaura tus partidas guardadas y savestates de todos los sistemas en un archivo ZIP", fontSize = 10.sp, color = Color(0xFFD8DEE9))
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = { exportLauncher.launch("RetroEMU_Saves_${System.currentTimeMillis()}.zip") },
                    enabled = !isProcessing,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF5E81AC)),
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Exportar ZIP", fontSize = 11.sp, color = Color.White)
                }

                Button(
                    onClick = { importLauncher.launch(arrayOf("application/zip", "application/x-zip-compressed")) },
                    enabled = !isProcessing,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFA3BE8C)),
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Icon(Icons.Default.Upload, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Restaurar ZIP", fontSize = 11.sp, color = Color(0xFF2E3440))
                }
            }
        }
    }
}

@Composable
fun StorageCleanupSection(
    context: Context,
    state: EmulatorState
) {
    val coroutineScope = rememberCoroutineScope()
    var report by remember { mutableStateOf<StorageReport?>(null) }
    var isCleaning by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        coroutineScope.launch(Dispatchers.IO) {
            val rep = StorageCleanupManager.analyzeStorageUsage(context, state)
            withContext(Dispatchers.Main) {
                report = rep
            }
        }
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFF282C37)),
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, Color(0xFFEBCB8B))
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.CleaningServices, contentDescription = null, tint = Color(0xFFEBCB8B), modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text("⚡ Gestor de Limpieza y Rendimiento de Almacenamiento", fontWeight = FontWeight.Bold, color = Color(0xFFECEFF4), fontSize = 13.sp)
                    Text("Escanea e identifica caché temporal, portadas huérfanas y archivos obsoletos", fontSize = 10.sp, color = Color(0xFFD8DEE9))
                }
            }

            report?.let { rep ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("• Portadas Caché: ${rep.cachedCoversCount} (${rep.formattedCoversSize})", fontSize = 11.sp, color = Color(0xFFECEFF4))
                        Text("• Portadas Huérfanas: ${rep.orphanedCoversCount}", fontSize = 11.sp, color = Color(0xFFEBCB8B))
                        Text("• Temp Extract: ${rep.formattedTempSize}", fontSize = 11.sp, color = Color(0xFFECEFF4))
                    }
                    Text(
                        text = rep.formattedTotalPurgable,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFA3BE8C),
                        fontSize = 14.sp
                    )
                }

                Button(
                    onClick = {
                        isCleaning = true
                        coroutineScope.launch(Dispatchers.IO) {
                            val result = StorageCleanupManager.performStorageCleanup(context, state)
                            val newRep = StorageCleanupManager.analyzeStorageUsage(context, state)
                            withContext(Dispatchers.Main) {
                                isCleaning = false
                                report = newRep
                                Toast.makeText(
                                    context,
                                    "⚡ Limpieza completada: ${result.formattedPurgedSize} liberados",
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                        }
                    },
                    enabled = !isCleaning && rep.totalPurgableBytes > 0L,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFBF616A)),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Icon(Icons.Default.DeleteSweep, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (isCleaning) "Limpiando..." else "Liberar Almacenamiento (${rep.formattedTotalPurgable})", fontSize = 11.sp, color = Color.White)
                }
            } ?: Text("Analizando almacenamiento...", fontSize = 11.sp, color = Color(0xFFD8DEE9))
        }
    }
}
