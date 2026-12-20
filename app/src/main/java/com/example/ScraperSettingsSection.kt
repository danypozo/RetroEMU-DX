package com.example

import android.content.Context
import android.content.res.Configuration
import android.widget.Toast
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
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.Star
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
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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

private data class ScraperSystemOption(
    val sysTag: String,
    val name: String
)

private val scraperSystemCatalog = listOf(
    ScraperSystemOption("NES", "Nintendo NES / Famicom"),
    ScraperSystemOption("GBA", "Game Boy Advance (GBA)"),
    ScraperSystemOption("32X", "Sega 32X (Super 32X / Mega 32X)"),
    ScraperSystemOption("GB", "Nintendo Game Boy (DMG-01)"),
    ScraperSystemOption("GBC", "Game Boy Color (CGB)"),
    ScraperSystemOption("SNES", "Super Nintendo (SNES)"),
    ScraperSystemOption("snes_msu1", "SNES MSU-1 (CD Audio/Video)"),
    ScraperSystemOption("satellaview", "Nintendo Satellaview (BS-X)"),
    ScraperSystemOption("sufami", "Sufami Turbo"),
    ScraperSystemOption("megadrive_msu", "Mega Drive MSU (Audio CD)"),
    ScraperSystemOption("GENESIS", "Sega Genesis / Mega Drive"),
    ScraperSystemOption("SMS", "Sega Master System"),
    ScraperSystemOption("SG1000", "Sega SG-1000"),
    ScraperSystemOption("GG", "Sega Game Gear"),
    ScraperSystemOption("PCE", "PC Engine / TG16"),
    ScraperSystemOption("pcenginecd", "PC Engine CD / TurboGrafx-CD"),
    ScraperSystemOption("SGX", "PC Engine SuperGrafx"),
    ScraperSystemOption("NGP", "Neo Geo Pocket"),
    ScraperSystemOption("NGPC", "Neo Geo Pocket Color"),
    ScraperSystemOption("WS", "WonderSwan"),
    ScraperSystemOption("WSC", "WonderSwan Color"),
    ScraperSystemOption("ATARI2600", "Atari 2600"),
    ScraperSystemOption("ATARI5200", "Atari 5200"),
    ScraperSystemOption("ATARI7800", "Atari 7800"),
    ScraperSystemOption("LYNX", "Atari Lynx"),
    ScraperSystemOption("CPS1", "Capcom CPS-1"),
    ScraperSystemOption("CPS2", "Capcom CPS-2"),
    ScraperSystemOption("CPS3", "Capcom CPS-3"),
    ScraperSystemOption("SEGACD", "Sega CD / Mega CD"),
    ScraperSystemOption("N64", "Nintendo 64"),
    ScraperSystemOption("PSX", "Sony PlayStation"),
    ScraperSystemOption("SATURN", "Sega Saturn"),
    ScraperSystemOption("DREAMCAST", "Sega Dreamcast"),
    ScraperSystemOption("NDS", "Nintendo DS"),
    ScraperSystemOption("3DS", "Nintendo 3DS"),
    ScraperSystemOption("neogeo", "SNK Neo Geo (AES / MVS)"),
    ScraperSystemOption("neogeocd", "SNK Neo Geo CD"),
    ScraperSystemOption("naomi", "Sega NAOMI (Arcade)"),
    ScraperSystemOption("naomi2", "Sega NAOMI 2 (Arcade)"),
    ScraperSystemOption("atomiswave", "Sammy Atomiswave (Arcade)"),
    ScraperSystemOption("gc", "Nintendo GameCube"),
    ScraperSystemOption("gchd", "Nintendo GameCube HD (Texturas)"),
    ScraperSystemOption("triforce", "Sega Triforce (Arcade)"),
    ScraperSystemOption("wii", "Nintendo Wii"),
    ScraperSystemOption("psp", "Sony PSP (PlayStation Portable)")
)

private fun getScraperRomCountForTag(state: EmulatorState, sysTag: String): Int {
    return when (sysTag) {
        "NES" -> state.nesRomList.size
        "GBA" -> state.gbaRomList.size
        "32X" -> state.sega32xRomList.size
        "GB" -> state.gbRomList.size
        "GBC" -> state.gbcRomList.size
        "SNES" -> state.snesRomList.size
        "snes_msu1" -> state.snesMsu1RomList.size
        "satellaview" -> state.satellaviewRomList.size
        "sufami" -> state.sufamiRomList.size
        "megadrive_msu" -> state.megadriveMsuRomList.size
        "GENESIS" -> state.segaGenesisRomList.size
        "SMS" -> state.segaMasterSystemRomList.size
        "SG1000" -> state.segaSg1000RomList.size
        "GG" -> state.segaGameGearRomList.size
        "PCE" -> state.pceRomList.size
        "pcenginecd" -> state.pceCdRomList.size
        "SGX" -> state.sgxRomList.size
        "NGP" -> state.ngpRomList.size
        "NGPC" -> state.ngpcRomList.size
        "WS" -> state.wsRomList.size
        "WSC" -> state.wscRomList.size
        "ATARI2600" -> state.atari2600RomList.size
        "ATARI5200" -> state.atari5200RomList.size
        "ATARI7800" -> state.atari7800RomList.size
        "LYNX" -> state.atariLynxRomList.size
        "CPS1" -> state.cps1RomList.size
        "CPS2" -> state.cps2RomList.size
        "CPS3" -> state.cps3RomList.size
        "SEGACD" -> state.segacdRomList.size
        "N64" -> state.n64RomList.size
        "PSX" -> state.psxRomList.size
        "SATURN" -> state.saturnRomList.size
        "DREAMCAST" -> state.dreamcastRomList.size
        "NDS" -> state.ndsRomList.size
        "3DS" -> state.n3dsRomList.size
        "neogeo" -> state.neoGeoRomList.size
        "neogeocd" -> state.neoGeoCdRomList.size
        "naomi" -> state.naomiRomList.size
        "naomi2" -> state.naomi2RomList.size
        "atomiswave" -> state.atomiswaveRomList.size
        "gc" -> state.gcRomList.size
        "gchd" -> state.gchdRomList.size
        "triforce" -> state.triforceRomList.size
        "wii" -> state.wiiRomList.size
        "psp" -> state.pspRomList.size
        else -> 0
    }
}

@Composable
fun ScraperSettingsSection(
    context: Context,
    state: EmulatorState,
    onScrapeSelectedSystems: (
        incNes: Boolean, incGba: Boolean, inc32x: Boolean, incGb: Boolean, incGbc: Boolean, incSnes: Boolean,
        incMsu1: Boolean, incSatellaview: Boolean, incSufami: Boolean, incMdMsu: Boolean, incGenesis: Boolean, incSms: Boolean, incSg1000: Boolean, incGg: Boolean, incPce: Boolean, incPceCd: Boolean, incSgx: Boolean,
        incNgp: Boolean, incNgpc: Boolean, incWs: Boolean, incWsc: Boolean,
        incAtari2600: Boolean, incAtari5200: Boolean, incAtari7800: Boolean, incAtariLynx: Boolean,
        incCps1: Boolean, incCps2: Boolean, incCps3: Boolean,
        incSegacd: Boolean, incN64: Boolean, incPsx: Boolean, incSaturn: Boolean, incDreamcast: Boolean,
        incNds: Boolean, inc3ds: Boolean,
        incNeoGeo: Boolean, incNeoGeoCd: Boolean,
        incNaomi: Boolean, incNaomi2: Boolean, incAtomiswave: Boolean,
        incGc: Boolean, incGchd: Boolean, incTriforce: Boolean, incWii: Boolean, incPsp: Boolean
    ) -> Unit,
    onCancelScraping: () -> Unit,
    onSkipScrapingStep: () -> Unit = {},
    onSetScrapeIncludeBoxarts: (Boolean) -> Unit,
    onSetScrapeIncludeWheels: (Boolean) -> Unit,
    onSetScrapeIncludeVideos: (Boolean) -> Unit,
    onSetScrapeIncludeDescriptions: (Boolean) -> Unit,
    onSetScrapeIncludeBezels: (Boolean) -> Unit,
    onSetScraperFallbackRegion: (String) -> Unit,
    onSetScrapeOnlyMissingMedia: (Boolean) -> Unit,
    onSetAutoAcceptRecommendedBoxart: (Boolean) -> Unit,
    onSetAutoDownloadBoxart: (Boolean) -> Unit,
    onSetScrapeLanguage: (String) -> Unit,
    onClearIgnoredBoxartRoms: () -> Unit,
    onClearBoxartsForSystem: (String) -> Unit,
    onClearAllBoxarts: () -> Unit,
    onDismissScraperSummaryDialog: () -> Unit,
    onRefreshRoms: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showSystemSelectorDialog by remember { mutableStateOf(false) }
    var confirmDeleteTag by remember { mutableStateOf<String?>(null) }
    var confirmDeleteName by remember { mutableStateOf<String?>(null) }

    val launchScraperForTags: (Set<String>) -> Unit = { tags ->
        onScrapeSelectedSystems(
            "NES" in tags,
            "GBA" in tags,
            "32X" in tags,
            "GB" in tags,
            "GBC" in tags,
            "SNES" in tags,
            "snes_msu1" in tags,
            "satellaview" in tags,
            "sufami" in tags,
            "megadrive_msu" in tags,
            "GENESIS" in tags,
            "SMS" in tags,
            "SG1000" in tags,
            "GG" in tags,
            "PCE" in tags,
            "pcenginecd" in tags,
            "SGX" in tags,
            "NGP" in tags,
            "NGPC" in tags,
            "WS" in tags,
            "WSC" in tags,
            "ATARI2600" in tags,
            "ATARI5200" in tags,
            "ATARI7800" in tags,
            "LYNX" in tags,
            "CPS1" in tags,
            "CPS2" in tags,
            "CPS3" in tags,
            "SEGACD" in tags,
            "N64" in tags,
            "PSX" in tags,
            "SATURN" in tags,
            "DREAMCAST" in tags,
            "NDS" in tags,
            "3DS" in tags,
            "neogeo" in tags,
            "neogeocd" in tags,
            "naomi" in tags,
            "naomi2" in tags,
            "atomiswave" in tags,
            "gc" in tags,
            "gchd" in tags,
            "triforce" in tags,
            "wii" in tags,
            "psp" in tags
        )
    }

    if (showSystemSelectorDialog) {
        ScraperSystemSelectorDialog(
            state = state,
            onDismiss = { showSystemSelectorDialog = false },
            onConfirmScrapeAll = {
                showSystemSelectorDialog = false
                launchScraperForTags(scraperSystemCatalog.map { it.sysTag }.toSet())
            },
            onConfirmScrapeSelected = { selectedTags ->
                showSystemSelectorDialog = false
                launchScraperForTags(selectedTags)
            },
            onRequestDeleteSystemBoxarts = { sysTag, name ->
                confirmDeleteTag = sysTag
                confirmDeleteName = name
            }
        )
    }

    if (confirmDeleteTag != null) {
        AlertDialog(
            onDismissRequest = { confirmDeleteTag = null },
            containerColor = Color(0xFF282C37),
            titleContentColor = Color(0xFFECEFF4),
            textContentColor = Color(0xFFD8DEE9),
            title = {
                Text(
                    text = if (confirmDeleteTag == "ALL") "Borrar TODAS las carátulas" else "Borrar carátulas de $confirmDeleteName",
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
            },
            text = {
                Text(
                    text = if (confirmDeleteTag == "ALL")
                        "¿Deseas eliminar todas las carátulas descargadas de todos los sistemas en Android/data?"
                    else
                        "¿Estás seguro de que deseas borrar las carátulas guardadas de $confirmDeleteName?",
                    fontSize = 12.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val tagToDelete = confirmDeleteTag!!
                        if (tagToDelete == "ALL") {
                            onClearAllBoxarts()
                            Toast.makeText(context, "Todas las carátulas han sido eliminadas", Toast.LENGTH_SHORT).show()
                        } else {
                            onClearBoxartsForSystem(tagToDelete)
                            Toast.makeText(context, "Carátulas de $confirmDeleteName eliminadas", Toast.LENGTH_SHORT).show()
                        }
                        confirmDeleteTag = null
                        onRefreshRoms()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFBF616A)),
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text("Borrar", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { confirmDeleteTag = null },
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text("Cancelar", color = Color(0xFFD8DEE9), fontSize = 11.sp)
                }
            }
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Main Scraper Action Card
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF282C37)),
            shape = RoundedCornerShape(10.dp)
        ) {
            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Download, contentDescription = null, tint = Color(0xFF88C0D0), modifier = Modifier.size(22.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text("Descargador de Carátulas (Scraper Libretro & Dan36 Wheels)", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color(0xFFECEFF4))
                        Text("Guardado en: Android/data/${context.packageName}/files/boxart/<SISTEMA>", fontSize = 10.sp, color = Color(0xFFA3BE8C))
                    }
                }

                // Modo Automático Inteligente (Libretro Thumbnails + Dan36 Wheels + Sinopsis/Vídeos/Bezels)
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = Color(0xFF1E222A),
                    border = BorderStroke(1.dp, Color(0xFF3B4252)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "🚀 Modo Automático Inteligente: Libretro Thumbnails, Dan36 Wheels, Bezels, Vídeos y Sinopsis",
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color(0xFF88C0D0),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                    )
                }

                // Progress bar when scraping
                if (state.isScraping) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Color(0xFF1E222A),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Scrapeando: ${state.scrapingCurrentSystem}", fontWeight = FontWeight.Bold, fontSize = 11.sp, color = Color(0xFF88C0D0))
                                Text("${(state.scrapingProgress * 100).toInt()}% (${state.scrapingProcessedItems}/${state.scrapingTotalItems})", fontWeight = FontWeight.Bold, fontSize = 11.sp, color = Color(0xFFA3BE8C))
                            }

                            LinearProgressIndicator(
                                progress = { state.scrapingProgress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(4.dp)),
                                color = Color(0xFFA3BE8C),
                                trackColor = Color(0xFF3B4252)
                            )

                            if (state.scrapingCurrentItem.isNotBlank()) {
                                Text("🎮 Juego actual: ${state.scrapingCurrentItem}", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color(0xFFECEFF4))
                            }

                            if (state.scrapingItemStatus.isNotBlank()) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (state.scrapingIsDownloading) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(12.dp),
                                            color = Color(0xFFEBCB8B),
                                            strokeWidth = 2.dp
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                    }
                                    Text("▶ Estado: ${state.scrapingItemStatus}", fontSize = 10.sp, color = if (state.scrapingIsDownloading) Color(0xFFEBCB8B) else Color(0xFF81A1C1))
                                }
                            }

                            if (state.scrapingIsDownloading) {
                                LinearProgressIndicator(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(4.dp)
                                        .clip(RoundedCornerShape(2.dp)),
                                    color = Color(0xFFEBCB8B),
                                    trackColor = Color(0xFF3B4252)
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text("🟢 Guardadas: ${state.scrapingFoundCount}", fontSize = 9.5.sp, color = Color(0xFFA3BE8C), fontWeight = FontWeight.Bold)
                                Text("⚪ En caché: ${state.scrapingAlreadyCachedCount}", fontSize = 9.5.sp, color = Color(0xFFD8DEE9))
                                Text("🔴 No halladas: ${state.scrapingNotFoundCount}", fontSize = 9.5.sp, color = Color(0xFFBF616A), fontWeight = FontWeight.Bold)
                            }

                            if (state.scrapingCurrentFoundName.isNotBlank()) {
                                Text("✓ Última carátula: ${state.scrapingCurrentFoundName}", fontSize = 9.5.sp, color = Color(0xFFA3BE8C), maxLines = 1)
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = { onCancelScraping() },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color(0xFFBF616A),
                                        contentColor = Color.White
                                    ),
                                    shape = RoundedCornerShape(8.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("cancel_batch_scrape_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Cancelar scraper",
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Cancelar", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                                }

                                Button(
                                    onClick = { onSkipScrapingStep() },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color(0xFFEBCB8B),
                                        contentColor = Color(0xFF1E222A)
                                    ),
                                    shape = RoundedCornerShape(8.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("skip_batch_scrape_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.SkipNext,
                                        contentDescription = "Saltar proceso actual",
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Saltar", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                                }
                            }
                        }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { showSystemSelectorDialog = true },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF88C0D0),
                                contentColor = Color(0xFF1E222A)
                            ),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("btn_open_scraper_systems_dialog")
                        ) {
                            Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Elegir Sistemas e Iniciar Scraper",
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.5.sp
                            )
                        }

                        OutlinedButton(
                            onClick = {
                                confirmDeleteTag = "ALL"
                                confirmDeleteName = "Todos los sistemas"
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 44.dp)
                                .testTag("btn_delete_all_boxarts"),
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, Color(0xFFBF616A).copy(alpha = 0.65f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFBF616A))
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = null, tint = Color(0xFFBF616A), modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Borrar Todas las Carátulas", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFFBF616A))
                        }
                    }
                }

                HorizontalDivider(color = Color(0xFF3B4252), thickness = 0.5.dp)

                // Fallback region selection
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Región simulada si el ROM no especifica región:", fontWeight = FontWeight.Bold, fontSize = 11.sp, color = Color(0xFF88C0D0))
                    Text("Si el nombre del ROM no incluye tag de región (ej. Sonic sin (U) o (E)), buscará en este orden preferido:", fontSize = 10.sp, color = Color(0xFFD8DEE9))

                    val regionOptions = listOf(
                        "USA, Europe" to "🌍 USA / Europe (Recomendado)",
                        "Europe" to "🇪🇺 Europe (PAL)",
                        "USA" to "🇺🇸 USA (NTSC-U)",
                        "Japan" to "🇯🇵 Japan (NTSC-J)",
                        "World" to "🌐 World / Global"
                    )
                    var regionDropdownExpanded by remember { mutableStateOf(false) }
                    val currentRegionLabel = regionOptions.firstOrNull { it.first == state.scraperFallbackRegion }?.second ?: state.scraperFallbackRegion

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFF2E3440), RoundedCornerShape(6.dp))
                            .clickable { regionDropdownExpanded = true }
                            .padding(horizontal = 12.dp, vertical = 9.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(currentRegionLabel, color = Color(0xFFECEFF4), fontSize = 11.5.sp)
                            Text("▼", color = Color(0xFF88C0D0), fontSize = 10.sp)
                        }

                        DropdownMenu(
                            expanded = regionDropdownExpanded,
                            onDismissRequest = { regionDropdownExpanded = false },
                            modifier = Modifier
                                .background(Color(0xFF2E3440))
                                .heightIn(max = 280.dp)
                        ) {
                            regionOptions.forEach { (code, label) ->
                                val isSel = state.scraperFallbackRegion == code
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            label,
                                            color = if (isSel) Color(0xFF88C0D0) else Color(0xFFECEFF4),
                                            fontSize = 11.5.sp,
                                            fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal
                                        )
                                    },
                                    modifier = Modifier.heightIn(min = 32.dp, max = 36.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 2.dp),
                                    onClick = {
                                        onSetScraperFallbackRegion(code)
                                        regionDropdownExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(color = Color(0xFF3B4252), thickness = 0.5.dp)

                // Media items options
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF2E3440), RoundedCornerShape(8.dp))
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Elementos a descargar en el Scraper:", fontWeight = FontWeight.Bold, fontSize = 11.sp, color = Color(0xFF88C0D0))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .weight(1f)
                                .clickable { onSetScrapeIncludeBoxarts(!state.scrapeIncludeBoxarts) }
                        ) {
                            Checkbox(
                                checked = state.scrapeIncludeBoxarts,
                                onCheckedChange = { onSetScrapeIncludeBoxarts(it) },
                                colors = CheckboxDefaults.colors(
                                    checkedColor = Color(0xFF88C0D0),
                                    uncheckedColor = Color(0xFF4C566A)
                                )
                            )
                            Text("🖼️ Carátulas (Libretro)", fontSize = 11.sp, color = Color(0xFFECEFF4))
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .weight(1f)
                                .clickable { onSetScrapeIncludeWheels(!state.scrapeIncludeWheels) }
                        ) {
                            Checkbox(
                                checked = state.scrapeIncludeWheels,
                                onCheckedChange = { onSetScrapeIncludeWheels(it) },
                                colors = CheckboxDefaults.colors(
                                    checkedColor = Color(0xFF88C0D0),
                                    uncheckedColor = Color(0xFF4C566A)
                                )
                            )
                            Text("🎯 Wheels / Logos (Dan36)", fontSize = 11.sp, color = Color(0xFFECEFF4))
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .weight(1f)
                                .clickable { onSetScrapeIncludeVideos(!state.scrapeIncludeVideos) }
                        ) {
                            Checkbox(
                                checked = state.scrapeIncludeVideos,
                                onCheckedChange = { onSetScrapeIncludeVideos(it) },
                                colors = CheckboxDefaults.colors(
                                    checkedColor = Color(0xFF88C0D0),
                                    uncheckedColor = Color(0xFF4C566A)
                                )
                            )
                            Text("🎬 Vídeos (Gameplay)", fontSize = 11.sp, color = Color(0xFFECEFF4))
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .weight(1f)
                                .clickable { onSetScrapeIncludeDescriptions(!state.scrapeIncludeDescriptions) }
                        ) {
                            Checkbox(
                                checked = state.scrapeIncludeDescriptions,
                                onCheckedChange = { onSetScrapeIncludeDescriptions(it) },
                                colors = CheckboxDefaults.colors(
                                    checkedColor = Color(0xFF88C0D0),
                                    uncheckedColor = Color(0xFF4C566A)
                                )
                            )
                            Text("📖 Descripción", fontSize = 11.sp, color = Color(0xFFECEFF4))
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .weight(1f)
                                .clickable { onSetScrapeIncludeBezels(!state.scrapeIncludeBezels) }
                        ) {
                            Checkbox(
                                checked = state.scrapeIncludeBezels,
                                onCheckedChange = { onSetScrapeIncludeBezels(it) },
                                colors = CheckboxDefaults.colors(
                                    checkedColor = Color(0xFF88C0D0),
                                    uncheckedColor = Color(0xFF4C566A)
                                )
                            )
                            Text("🔮 Bezels (The Bezel Project)", fontSize = 11.sp, color = Color(0xFFECEFF4))
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSetScrapeOnlyMissingMedia(!state.scrapeOnlyMissingMedia) }
                    ) {
                        Checkbox(
                            checked = state.scrapeOnlyMissingMedia,
                            onCheckedChange = { onSetScrapeOnlyMissingMedia(it) },
                            colors = CheckboxDefaults.colors(
                                checkedColor = Color(0xFF88C0D0),
                                uncheckedColor = Color(0xFF4C566A)
                            )
                        )
                        Text("🧩 Completar medios faltantes (Scrapear wheels/vídeos aunque exista foto)", fontSize = 11.sp, color = Color(0xFFECEFF4))
                    }

                    Spacer(modifier = Modifier.height(4.dp))
                    Text("Idioma de Descripción:", fontWeight = FontWeight.Bold, fontSize = 11.sp, color = Color(0xFF88C0D0))

                    val langOptions = listOf(
                        "es" to "🇪🇸 Español",
                        "en" to "🇬🇧 English",
                        "fr" to "🇫🇷 Français",
                        "de" to "🇩🇪 Deutsch",
                        "it" to "🇮🇹 Italiano"
                    )
                    var langDropdownExpanded by remember { mutableStateOf(false) }
                    val currentLangLabel = langOptions.firstOrNull { it.first == state.scrapeLanguage }?.second ?: state.scrapeLanguage

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFF1E222A), RoundedCornerShape(6.dp))
                            .clickable { langDropdownExpanded = true }
                            .padding(horizontal = 12.dp, vertical = 9.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(currentLangLabel, color = Color(0xFFECEFF4), fontSize = 11.5.sp)
                            Text("▼", color = Color(0xFF88C0D0), fontSize = 10.sp)
                        }

                        DropdownMenu(
                            expanded = langDropdownExpanded,
                            onDismissRequest = { langDropdownExpanded = false },
                            modifier = Modifier
                                .background(Color(0xFF2E3440))
                                .heightIn(max = 280.dp)
                        ) {
                            langOptions.forEach { (code, label) ->
                                val isSel = state.scrapeLanguage == code
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            label,
                                            color = if (isSel) Color(0xFF88C0D0) else Color(0xFFECEFF4),
                                            fontSize = 11.5.sp,
                                            fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal
                                        )
                                    },
                                    modifier = Modifier.heightIn(min = 32.dp, max = 36.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 2.dp),
                                    onClick = {
                                        onSetScrapeLanguage(code)
                                        langDropdownExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(color = Color(0xFF3B4252), thickness = 0.5.dp)

                // Auto-accept recommended boxarts switch
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF2E3440), RoundedCornerShape(8.dp))
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Star,
                                contentDescription = null,
                                tint = Color(0xFFA3BE8C),
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                "Auto-aceptar carátulas recomendadas",
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                color = Color(0xFFECEFF4)
                            )
                        }
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            "Si la ROM no coincide exactamente pero Libretro tiene el juego con alta coincidencia, lo asignará automáticamente sin pausar el scrapeo.",
                            fontSize = 10.sp,
                            color = Color(0xFFD8DEE9).copy(alpha = 0.8f),
                            lineHeight = 14.sp
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Switch(
                        checked = state.autoAcceptRecommendedBoxart,
                        onCheckedChange = { onSetAutoAcceptRecommendedBoxart(it) },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = Color(0xFFA3BE8C),
                            uncheckedThumbColor = Color(0xFFD8DEE9),
                            uncheckedTrackColor = Color(0xFF4C566A)
                        )
                    )
                }

                HorizontalDivider(color = Color(0xFF3B4252), thickness = 0.5.dp)

                // Descargar carátulas automáticamente switch
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF2E3440), RoundedCornerShape(8.dp))
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Download,
                                contentDescription = null,
                                tint = Color(0xFF88C0D0),
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                "Descargar carátula, wheel, descripción y vídeo automáticamente",
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                color = Color(0xFFECEFF4)
                            )
                        }
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            "Descargar automáticamente carátula, wheel (logo), descripción y vídeo de YouTube para todos los sistemas al escanear carpetas o entrar al sistema en segundo plano. Si está desactivado, solo descargará cuando inicies el Scraper manual.",
                            fontSize = 10.sp,
                            color = Color(0xFFD8DEE9).copy(alpha = 0.8f),
                            lineHeight = 14.sp
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Switch(
                        checked = state.autoDownloadBoxart,
                        onCheckedChange = { onSetAutoDownloadBoxart(it) },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = Color(0xFF88C0D0),
                            uncheckedThumbColor = Color(0xFFD8DEE9),
                            uncheckedTrackColor = Color(0xFF4C566A)
                        )
                    )
                }

                if (state.ignoredBoxartRoms.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFF2E3440), RoundedCornerShape(8.dp))
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "Juegos ignorados (borrados definitivamente): ${state.ignoredBoxartRoms.size}",
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                color = Color(0xFFEBCB8B)
                            )
                            Text(
                                "Las carátulas borradas no volverán a descargarse solas.",
                                fontSize = 10.sp,
                                color = Color(0xFFD8DEE9).copy(alpha = 0.8f)
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        OutlinedButton(
                            onClick = { onClearIgnoredBoxartRoms() },
                            shape = RoundedCornerShape(6.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFF88C0D0)),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text("Restablecer", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                HorizontalDivider(color = Color(0xFF3B4252), thickness = 0.5.dp)

                if (state.showScraperSummaryDialog) {
                    ScraperSummaryDialog(
                        summaryList = state.scraperSummaryList,
                        onDismiss = { onDismissScraperSummaryDialog() }
                    )
                }
            }
        }
    }
}

@Composable
private fun ScraperSystemSelectorDialog(
    state: EmulatorState,
    onDismiss: () -> Unit,
    onConfirmScrapeAll: () -> Unit,
    onConfirmScrapeSelected: (Set<String>) -> Unit,
    onRequestDeleteSystemBoxarts: (sysTag: String, name: String) -> Unit
) {
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE ||
        configuration.screenWidthDp > configuration.screenHeightDp
    val maxDialogHeight = (configuration.screenHeightDp * if (isLandscape) 0.90f else 0.84f).dp

    var searchQuery by rememberSaveable { mutableStateOf("") }
    var filterMode by rememberSaveable { mutableStateOf("ALL") } // "ALL", "WITH_GAMES", "SELECTED"
    var selectedTags by remember { mutableStateOf<Set<String>>(emptySet()) }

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
        scraperSystemCatalog
            .map { option -> option to getScraperRomCountForTag(state, option.sysTag) }
            .sortedWith(
                compareByDescending<Pair<ScraperSystemOption, Int>> { it.second > 0 }
                    .thenBy { it.first.name.lowercase() }
            )
    }

    val systemsWithGamesCount = remember(allSystemsWithCounts) {
        allSystemsWithCounts.count { it.second > 0 }
    }

    val filteredSystems = remember(allSystemsWithCounts, searchQuery, filterMode, selectedTags) {
        val q = searchQuery.trim().lowercase()
        allSystemsWithCounts.filter { (option, count) ->
            val matchesQuery = q.isEmpty() ||
                option.name.lowercase().contains(q) ||
                option.sysTag.lowercase().contains(q)
            val matchesFilter = when (filterMode) {
                "WITH_GAMES" -> count > 0
                "SELECTED" -> option.sysTag in selectedTags
                else -> true
            }
            matchesQuery && matchesFilter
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
                .fillMaxWidth(0.94f)
                .widthIn(max = 560.dp)
                .heightIn(max = maxDialogHeight)
                .testTag("dialog_scraper_system_selector")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Header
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
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    Brush.linearGradient(
                                        listOf(Color(0xFF2E3B4E), Color(0xFF243447))
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Download,
                                contentDescription = null,
                                tint = Color(0xFF88C0D0),
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Sistemas a Scrapear",
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                color = Color(0xFFECEFF4)
                            )
                            Text(
                                text = "Elige uno, varios o todos los sistemas",
                                fontSize = 11.sp,
                                color = Color(0xFF88C0D0)
                            )
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("btn_close_scraper_selector")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Cerrar",
                            tint = Color(0xFFD8DEE9)
                        )
                    }
                }

                // Quick action banner: Scrape ALL systems in 1 tap
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFF24332C),
                    border = BorderStroke(1.dp, Color(0xFFA3BE8C).copy(alpha = 0.65f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onConfirmScrapeAll() }
                        .testTag("btn_scrape_all_systems")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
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
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "Scrapear todos (${allSystemsWithCounts.size})",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = Color(0xFFECEFF4)
                                )
                                Text(
                                    text = "Descarga carátulas y medios de todas las consolas",
                                    fontSize = 10.5.sp,
                                    color = Color(0xFFA3BE8C)
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color(0xFFA3BE8C)
                        ) {
                            Text(
                                text = "TODOS",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFF1B2230),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }

                HorizontalDivider(color = Color(0xFF3B4252), thickness = 0.5.dp)

                // Search bar
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = {
                        Text(
                            text = "Buscar sistema (ej. Mega Drive, SNES, PSP...)",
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
                                modifier = Modifier.size(36.dp)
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
                        .testTag("input_search_scraper_system"),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color(0xFFECEFF4),
                        unfocusedTextColor = Color(0xFFECEFF4),
                        focusedBorderColor = Color(0xFF88C0D0),
                        unfocusedBorderColor = Color(0xFF4C566A),
                        focusedContainerColor = Color(0xFF141924),
                        unfocusedContainerColor = Color(0xFF141924)
                    )
                )

                // Filter chips + quick selection helpers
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
                        modifier = Modifier
                            .height(34.dp)
                            .testTag("chip_scraper_filter_all"),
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
                        modifier = Modifier
                            .height(34.dp)
                            .testTag("chip_scraper_filter_with_games"),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Color(0xFF88C0D0),
                            selectedLabelColor = Color(0xFF1B2230),
                            containerColor = Color(0xFF282C37),
                            labelColor = Color(0xFFD8DEE9)
                        )
                    )
                    if (selectedTags.isNotEmpty()) {
                        FilterChip(
                            selected = filterMode == "SELECTED",
                            onClick = { filterMode = if (filterMode == "SELECTED") "ALL" else "SELECTED" },
                            label = {
                                Text(
                                    "Elegidos (${selectedTags.size})",
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            },
                            modifier = Modifier
                                .height(34.dp)
                                .testTag("chip_scraper_filter_selected"),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = Color(0xFFA3BE8C),
                                selectedLabelColor = Color(0xFF1B2230),
                                containerColor = Color(0xFF282C37),
                                labelColor = Color(0xFFA3BE8C)
                            )
                        )
                    }
                    if (filteredSystems.isNotEmpty()) {
                        TextButton(
                            onClick = {
                                selectedTags = selectedTags + filteredSystems.map { it.first.sysTag }
                            },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                            modifier = Modifier
                                .height(34.dp)
                                .testTag("btn_select_visible_scraper_systems")
                        ) {
                            Text("Marcar visibles", fontSize = 11.sp, color = Color(0xFF88C0D0))
                        }
                    }
                    if (selectedTags.isNotEmpty()) {
                        TextButton(
                            onClick = {
                                selectedTags = emptySet()
                                if (filterMode == "SELECTED") filterMode = "ALL"
                            },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                            modifier = Modifier
                                .height(34.dp)
                                .testTag("btn_clear_scraper_selection")
                        ) {
                            Text("Limpiar", fontSize = 11.sp, color = Color(0xFFBF616A))
                        }
                    }
                }

                // Systems checklist
                if (filteredSystems.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .heightIn(min = 120.dp),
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
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(filteredSystems, key = { it.first.sysTag }) { (option, romCount) ->
                            val isSelected = option.sysTag in selectedTags
                            val toggleSelection = {
                                selectedTags = if (isSelected) {
                                    selectedTags - option.sysTag
                                } else {
                                    selectedTags + option.sysTag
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
                                    .testTag("scraper_system_item_${option.sysTag}")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 50.dp)
                                        .padding(start = 10.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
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
                                        modifier = Modifier.size(28.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = option.name,
                                            fontSize = 12.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            color = Color(0xFFECEFF4),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = if (romCount > 0) "$romCount juegos detectados" else "Sin juegos en caché",
                                            fontSize = 10.sp,
                                            color = if (romCount > 0) Color(0xFF88C0D0) else Color(0xFF81A1C1).copy(alpha = 0.7f),
                                            maxLines = 1
                                        )
                                    }
                                    if (isSelected) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = "Seleccionado",
                                            tint = Color(0xFFA3BE8C),
                                            modifier = Modifier
                                                .padding(end = 4.dp)
                                                .size(18.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = { onRequestDeleteSystemBoxarts(option.sysTag, option.name) },
                                        modifier = Modifier
                                            .size(48.dp)
                                            .testTag("btn_delete_boxarts_${option.sysTag}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Delete,
                                            contentDescription = "Eliminar carátulas de ${option.name}",
                                            tint = Color(0xFFBF616A),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = Color(0xFF3B4252), thickness = 0.5.dp)

                // Footer actions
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
                            .testTag("btn_cancel_scraper_selector")
                    ) {
                        Text("Cancelar", fontSize = 12.sp, color = Color(0xFFD8DEE9))
                    }
                    Button(
                        onClick = { onConfirmScrapeSelected(selectedTags) },
                        enabled = selectedTags.isNotEmpty(),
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
                            .testTag("btn_confirm_scraper_selected")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Download,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = when (selectedTags.size) {
                                0 -> "Elige sistema"
                                1 -> "Scrapear 1 sistema"
                                else -> "Scrapear (${selectedTags.size})"
                            },
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
