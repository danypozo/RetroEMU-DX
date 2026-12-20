package com.example

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import android.content.res.Configuration
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import java.io.File
import java.util.Locale

private fun formatBiosByteSize(bytes: Long): String {
    return when {
        bytes < 1024L -> "$bytes B"
        bytes < 1024L * 1024L -> String.format(Locale.US, "%.0f KB", bytes / 1024f)
        else -> String.format(Locale.US, "%.2f MB", bytes / (1024f * 1024f))
    }
}

@Composable
fun BiosManagementSubTab(
    state: EmulatorState,
    onSetSkipBiosForSystem: (String, Boolean) -> Unit,
    onSelectActiveBios: (String, String) -> Unit,
    onRefreshBiosStatus: () -> Unit,
    onImportBiosFiles: (List<Uri>) -> Unit,
    onSelectBiosFolder: (Uri) -> Unit,
    onSetBiosLanguage: (String) -> Unit = {},
    onSetN3dsLanguage: (String) -> Unit = {},
    onSetPspLanguage: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE ||
        configuration.screenWidthDp > configuration.screenHeightDp
    var biosLocalRevision by remember { mutableIntStateOf(0) }

    val biosFilesPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris: List<Uri> ->
        if (uris.isNotEmpty()) {
            onImportBiosFiles(uris)
            biosLocalRevision++
        }
    }

    val biosFolderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        if (uri != null) {
            onSelectBiosFolder(uri)
            biosLocalRevision++
        }
    }

    // SUBTAB 2: GESTIÓN DE FIRMWARE / BIOS MULTI-SISTEMA
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        val biosLanguages = listOf(
            "spanish" to "🇪🇸 Castellano / Español (Predeterminado)",
            "english" to "🇬🇧 English / Inglés",
            "french" to "🇫🇷 Français / Francés",
            "german" to "🇩🇪 Deutsch / Alemán",
            "italian" to "🇮🇹 Italiano",
            "japanese" to "🇯🇵 日本語 / Japonés"
        )
        val currentBiosLangCode = state.biosLanguage.ifBlank { "spanish" }
        val currentBiosLangLabel = biosLanguages.firstOrNull { it.first.equals(currentBiosLangCode, ignoreCase = true) }?.second ?: "🇪🇸 Castellano / Español (Predeterminado)"
        var expandedBiosLangDropdown by remember { mutableStateOf(false) }

        var biosSystemTab by remember { mutableIntStateOf(0) }
        var expandedBiosSystemDropdown by remember { mutableStateOf(false) }
        val biosSystemEntries = remember {
            listOf(
                BiosSystemEntry(
                    key = "gb",
                    dropdownLabel = "🎮 Game Boy",
                    title = "BIOS Game Boy (DMG)",
                    info = "🟢 OPCIONAL: 'gb_bios.bin' (256 B) activa la animación oficial de arranque original de Game Boy en Gambatte y mGBA.",
                    icon = Icons.Default.Gamepad
                ),
                BiosSystemEntry(
                    key = "gbc",
                    dropdownLabel = "🌈 Game Boy Color",
                    title = "BIOS Game Boy Color (GBC)",
                    info = "🟢 OPCIONAL: 'gbc_bios.bin' (2048 B) activa la animación original de arranque y paletas DMG/GBC en Gambatte y mGBA.",
                    icon = Icons.Default.Gamepad
                ),
                BiosSystemEntry(
                    key = "gba",
                    dropdownLabel = "🟣 Game Boy Advance",
                    title = "BIOS Game Boy Advance (GBA)",
                    info = "🟣 OPCIONAL: El núcleo mGBA emula la BIOS por software (HLE), pero agregar 'gba_bios.bin' (16384 B / 16 KB) activa el logo oficial de Nintendo y mejora la compatibilidad.",
                    icon = Icons.Default.Gamepad
                ),
                BiosSystemEntry(
                    key = "nes",
                    dropdownLabel = "🔴 Nintendo NES / FDS",
                    title = "BIOS Nintendo NES / FDS",
                    info = "🟢 NO REQUIERE BIOS PARA CARTUCHOS NES: Los núcleos emulan el hardware por software. Sólo juegos en formato Famicom Disk System (.fds) solicitan 'disksys.rom' (8192 B).",
                    icon = Icons.Default.Tv
                ),
                BiosSystemEntry(
                    key = "snes",
                    dropdownLabel = "🕹️ Super Nintendo",
                    title = "Firmware Especial SNES / Co-Procesadores",
                    info = "🟡 OPCIONAL: BS-X.bin (Satellaview), ST0010.bin (DSP Seta), cx4.bin (Mega Man X2/X3) y dsp1.bin sólo se requieren para ROMs específicas con co-procesadores.",
                    icon = Icons.Default.Gamepad
                ),
                BiosSystemEntry(
                    key = "snes_msu1",
                    dropdownLabel = "📀 SNES MSU-1 Audio CD",
                    title = "Firmware Especial SNES MSU-1",
                    info = "🟡 OPCIONAL: Las pistas de audio PCM se leen directamente desde la carpeta del juego. Se soportan firmwares de co-procesadores especiales como cx4.bin o dsp1.bin si el juego base lo requiere.",
                    icon = Icons.Default.Gamepad
                ),
                BiosSystemEntry(
                    key = "sms",
                    dropdownLabel = "📟 Sega Master System",
                    title = "BIOS Sega Master System",
                    info = "📺 OPCIONAL: 'bios.sms', 'bios_E.sms', 'bios_U.sms' o 'bios_J.sms' (8 KB a 256 KB) permiten ver la pantalla de inicio original de Master System en Gearsystem.",
                    icon = Icons.Default.Tv
                ),
                BiosSystemEntry(
                    key = "gamegear",
                    dropdownLabel = "👾 Sega Game Gear",
                    title = "BIOS Sega Game Gear",
                    info = "👾 OPCIONAL: 'bios.gg' o 'gg_bios.bin' (1 KB a 64 KB) activa el logo de arranque de Sega Game Gear en Gearsystem.",
                    icon = Icons.Default.Gamepad
                ),
                BiosSystemEntry(
                    key = "megadrive",
                    dropdownLabel = "⚡ Sega Mega Drive",
                    title = "BIOS Sega Mega Drive / Genesis TMSS",
                    info = "⚡ OPCIONAL: 'bios_MD.bin' o 'bios_GEN.bin' o 'tmss.md' (2048 B) muestra la pantalla de seguridad de licencia TMSS de Sega al iniciar juegos en Genesis Plus GX.",
                    icon = Icons.Default.Bolt
                ),
                BiosSystemEntry(
                    key = "32x",
                    dropdownLabel = "🌟 Sega 32X",
                    title = "BIOS Sega 32X (Trío de Firmwares)",
                    info = "🔴 REQUERIDAS PARA SEGA 32X: PicoDrive requiere los 3 archivos en /system/: 32X_G_BIOS.BIN (256 B), 32X_M_BIOS.BIN (2048 B) y 32X_S_BIOS.BIN (1024 B).",
                    icon = Icons.Default.Star
                ),
                BiosSystemEntry(
                    key = "pce",
                    dropdownLabel = "📟 PC Engine / TG16",
                    title = "System Cards PC Engine / TG16 CD",
                    info = "📟 REQUERIDAS PARA JUEGOS CD: syscard3.pce (262144 B / 256 KB) es la tarjeta System Card v3.0 necesaria para arrancar juegos PC Engine CD y TurboGrafx CD.",
                    icon = Icons.Default.Tv
                ),
                BiosSystemEntry(
                    key = "supergrafx",
                    dropdownLabel = "🚀 PC Engine SuperGrafx",
                    title = "System Cards PC Engine SuperGrafx",
                    info = "📟 OPCIONAL / CD: syscard3.pce (262144 B / 256 KB) para compatibilidad con discos y tarjetas SuperGrafx.",
                    icon = Icons.Default.Tv
                ),
                BiosSystemEntry(
                    key = "ngp",
                    dropdownLabel = "💙 Neo Geo Pocket",
                    title = "BIOS Neo Geo Pocket",
                    info = "💎 OPCIONAL: npbios.bin (65536 B / 64 KB) activa la pantalla de inicio original de Neo Geo Pocket.",
                    icon = Icons.Default.Gamepad
                ),
                BiosSystemEntry(
                    key = "ngpc",
                    dropdownLabel = "💎 Neo Geo Pocket Color",
                    title = "BIOS Neo Geo Pocket Color",
                    info = "💎 OPCIONAL: npbios.bin (65536 B / 64 KB) activa la pantalla de inicio original de Neo Geo Pocket Color.",
                    icon = Icons.Default.Gamepad
                ),
                BiosSystemEntry(
                    key = "ws",
                    dropdownLabel = "🦢 Bandai WonderSwan",
                    title = "BIOS Bandai WonderSwan",
                    info = "🐧 OPCIONAL: wonder.bin (4096 B / 8192 B) activa la animación de arranque de Bandai WonderSwan.",
                    icon = Icons.Default.Gamepad
                ),
                BiosSystemEntry(
                    key = "wsc",
                    dropdownLabel = "🌈 Bandai WonderSwan Color",
                    title = "BIOS Bandai WonderSwan Color",
                    info = "🌈 OPCIONAL: wonder.bin (4096 B / 8192 B) activa la animación de arranque de Bandai WonderSwan Color.",
                    icon = Icons.Default.Gamepad
                ),
                BiosSystemEntry(
                    key = "atari5200",
                    dropdownLabel = "🕹️ Atari 5200",
                    title = "BIOS Atari 5200",
                    info = "🕹️ RECOMENDADA: '5200.rom' (2048 B / 2 KB) es la BIOS del sistema operativo requerida por Atari800 y a5200.",
                    icon = Icons.Default.Gamepad
                ),
                BiosSystemEntry(
                    key = "atari7800",
                    dropdownLabel = "🕹️ Atari 7800",
                    title = "BIOS Atari 7800",
                    info = "🕹️ OPCIONAL: '7800 BIOS (U).rom' (4096 B / 4 KB) permite la animación de inicio oficial de Atari 7800 ProSystem.",
                    icon = Icons.Default.Gamepad
                ),
                BiosSystemEntry(
                    key = "atarilynx",
                    dropdownLabel = "🐱 Atari Lynx",
                    title = "BIOS Atari Lynx",
                    info = "🐱 REQUERIDA: 'lynxboot.img' (512 B) es la BIOS oficial necesaria para arrancar juegos en Handy y Beetle Lynx.",
                    icon = Icons.Default.Gamepad
                ),
                BiosSystemEntry(
                    key = "n64",
                    dropdownLabel = "🪐 Nintendo 64",
                    title = "BIOS / IPL Nintendo 64",
                    info = "🪐 OPCIONAL: Mupen64Plus emula la consola sin BIOS. Para el accesorio 64DD se soporta '64DD_IPL_US.bin' o '64DD_IPL_JP.bin'.",
                    icon = Icons.Default.Gamepad
                ),
                BiosSystemEntry(
                    key = "psx",
                    dropdownLabel = "🎮 Sony PlayStation (PSX)",
                    title = "BIOS Sony PlayStation (PSX / PS1)",
                    info = "🎮 RECOMENDADA: 'scph5501.bin' (512 KB, USA), 'scph5502.bin' (PAL) o 'scph1001.bin' permiten arrancar la intro original oficial de Sony PlayStation y garantizan 100% de compatibilidad en SwanStation y PCSX ReARMed.",
                    icon = Icons.Default.Gamepad
                ),
                BiosSystemEntry(
                    key = "segacd",
                    dropdownLabel = "💿 Sega CD / Mega CD",
                    title = "BIOS Sega CD / Mega CD",
                    info = "CD REQUERIDA PARA DISCOS CD: 'bios_CD_U.bin' (USA), 'bios_CD_E.bin' (Europa) o 'bios_CD_J.bin' (Japón) de 128 KB para arrancar juegos de Sega CD en Genesis Plus GX y PicoDrive.",
                    icon = Icons.Default.Tv
                ),
                BiosSystemEntry(
                    key = "dreamcast",
                    dropdownLabel = "🌀 Sega Dreamcast",
                    title = "BIOS Sega Dreamcast (Flycast)",
                    info = "🌀 DREAMCAST: 'dc_boot.bin' (2 MB, Boot ROM) activa la intro 3D original con música y menú de Sega. 'dc_flash.bin' (o dc_nvmem.bin, 128 KB) guarda idioma y región. Las tarjetas de memoria VMU (vmu_save_*.bin) son gestionadas de forma dinámica y exclusiva por Flycast dentro de la carpeta de guardados de Dreamcast.",
                    icon = Icons.Default.Tv
                ),
                BiosSystemEntry(
                    key = "saturn",
                    dropdownLabel = "🪐 Sega Saturn",
                    title = "BIOS Sega Saturn (YabaSanshiro / Beetle Saturn / Kronos)",
                    info = "🪐 RECOMENDADA: 'sega_101.bin' (512 KB, NTSC-J/U) o 'mpr-17933.bin' (512 KB, PAL Europa) o 'saturn_bios.bin' mejoran la compatibilidad y activan la animación original de Sega Saturn.",
                    icon = Icons.Default.VideogameAsset
                ),
                BiosSystemEntry(
                    key = "nds",
                    dropdownLabel = "📱 Nintendo DS",
                    title = "Firmware y BIOS Nintendo DS (melonDS / DeSmuME)",
                    info = "📱 OPCIONAL: melonDS emula la consola por software (HLE) sin necesidad de BIOS. Agregar 'bios7.bin' (16 KB), 'bios9.bin' (4 KB) y 'firmware.bin' (256 KB) activa el menú original de Nintendo DS, el reloj, la personalización de usuario y la animación de inicio oficial.",
                    icon = Icons.Default.SportsEsports
                ),
                BiosSystemEntry(
                    key = "neogeo",
                    dropdownLabel = "🔴 SNK Neo Geo",
                    title = "BIOS SNK Neo Geo (MVS / AES)",
                    info = "🔴 REQUERIDA: 'neogeo.zip' contiene los archivos de BIOS oficial de SNK Neo Geo (asia-s3.rom, sp-s2.sp1, uni-bios.rom, etc.). FinalBurn Neo lo busca en /system/ o en la carpeta de ROMs de Neo Geo.",
                    icon = Icons.Default.VideogameAsset
                ),
                BiosSystemEntry(
                    key = "neogeocd",
                    dropdownLabel = "💿 SNK Neo Geo CD",
                    title = "BIOS SNK Neo Geo CD (CDZ / NeoCD)",
                    info = "💿 RECOMENDADA: El core NeoCD incluye soporte HLE, pero añadir 'neocd.zip' (o 'uni-bioscd.rom' / 'neocd.bin' / '000-lo.lo') activa la BIOS original de SNK Neo Geo CD y garantiza 100% de compatibilidad con pistas CD e intros.",
                    icon = Icons.Default.Album
                ),
                BiosSystemEntry(
                    key = "naomi",
                    dropdownLabel = "🕹️ Sega NAOMI",
                    title = "BIOS Sega NAOMI (Flycast)",
                    info = "🕹️ REQUERIDA PARA NAOMI: 'naomi.zip' es obligatoria para que Flycast arranque placas arcade Sega NAOMI. Se instala automáticamente en /system/dc/naomi.zip. Opcionales: 'hod2bios.zip' y 'f355bios.zip'.",
                    icon = Icons.Default.VideogameAsset
                ),
                BiosSystemEntry(
                    key = "naomi2",
                    dropdownLabel = "🏎️ Sega NAOMI 2",
                    title = "BIOS Sega NAOMI 2 (Flycast)",
                    info = "🏎️ REQUERIDA PARA NAOMI 2: 'naomi2.zip' es obligatoria para que Flycast arranque juegos de Sega NAOMI 2 (Virtua Fighter 4, Initial D, Beach Spikers, etc.). Se instala automáticamente en /system/dc/naomi2.zip.",
                    icon = Icons.Default.VideogameAsset
                ),
                BiosSystemEntry(
                    key = "atomiswave",
                    dropdownLabel = "⚡ Sammy Atomiswave",
                    title = "BIOS Sammy Atomiswave (Flycast)",
                    info = "⚡ REQUERIDA PARA ATOMISWAVE: 'awbios.zip' es obligatoria para que Flycast arranque juegos de Sammy Atomiswave. Se instala automáticamente en /system/dc/awbios.zip.",
                    icon = Icons.Default.Bolt
                ),
                BiosSystemEntry(
                    key = "gc",
                    dropdownLabel = "🟣 Nintendo GameCube",
                    title = "BIOS / IPL Nintendo GameCube (Dolphin)",
                    info = "🟣 OPCIONAL (SOPORTE MULTI-REGIÓN USA / EUR / JAP): Puedes cargar las 3 BIOS de GameCube (2 MB c/u) al mismo tiempo aunque las 3 se llamen 'IPL.bin'. La app detecta automáticamente su región interna (CRC32/cabecera) y las separa en GC/USA/IPL.bin, GC/EUR/IPL.bin y GC/JAP/IPL.bin (o puedes nombrarlas IPL_USA.bin, IPL_EUR.bin, IPL_JAP.bin).",
                    icon = Icons.Default.SportsEsports
                ),
                BiosSystemEntry(
                    key = "gchd",
                    dropdownLabel = "✨ Nintendo GameCube HD",
                    title = "BIOS / Texturas HD Nintendo GameCube HD (Dolphin)",
                    info = "✨ SIN DUPLICAR ROMs: Coloca los packs de texturas HD (carpetas con el GameID como 'GZLE01' o archivos .zip) en 'roms/gchd/'. La app toma automáticamente la ISO/RVZ base desde 'roms/gc/' y activa 'Load Custom Textures' en Dolphin al vuelo.",
                    icon = Icons.Default.AutoAwesome
                ),
                BiosSystemEntry(
                    key = "triforce",
                    dropdownLabel = "🔱 Sega Triforce",
                    title = "Placa Arcade Sega Triforce (Dolphin Triforce AM-Baseboard)",
                    info = "🔱 NO REQUIERE BIOS (AM-BASEBOARD NATIVA): El núcleo Dolphin integrado emula directamente las placas Sega AM-Baseboard, JVS I/O, volante Mario Kart Arcade GP, cabina F-Zero AX y lector de tarjetas IC sin requerir BIOS. Opcionalmente puedes añadir 'segaboot.gcm' para el Menú Test Arcade.",
                    icon = Icons.Default.VideogameAsset
                ),
                BiosSystemEntry(
                    key = "n3ds",
                    dropdownLabel = "🕹️ Nintendo 3DS",
                    title = "Claves AES y BootROM Nintendo 3DS (Citra / Azahar)",
                    info = "🕹️ OPCIONAL / ROMs CIFRADAS: Las ROMs desencriptadas (.3ds / .cci / .cxi / .3dsx) arrancan directamente por HLE sin archivos externos. Para cargar ROMs cifradas o juegos con encriptación Seed, añade 'aes_keys.txt' y 'seeddb.bin'. Opcionalmente puedes añadir 'boot9.bin' y 'boot11.bin' (64 KB c/u). La app los instala automáticamente en Citra/sysdata/.",
                    icon = Icons.Default.SportsEsports
                ),
                BiosSystemEntry(
                    key = "psp",
                    dropdownLabel = "🎮 Sony PSP",
                    title = "Intro BIOS Oficial y Recursos PPGe Sony PSP (PPSSPP)",
                    info = "🎬 INTRO BIOS INTEGRADA + RECURSOS PPGe: Aunque PPSSPP emula el firmware por HLE sin requerir BIOS para cargar juegos, la app instala automáticamente 'PPSSPP/psp_bios_intro.mp4' en la carpeta BIOS de PSP para reproducir la intro clásica de Sony PSP al iniciar (o saltarla activando Fast Boot / Skip BIOS), junto con 'ppge_atlas.zim' y las fuentes 'flash0/font/ltn0..15.pgf'.",
                    icon = Icons.Default.Gamepad
                ),
                BiosSystemEntry(
                    key = "satellaview",
                    dropdownLabel = "📡 Nintendo Satellaview",
                    title = "BIOS Nintendo Satellaview (BS-X)",
                    info = "📡 OPCIONAL / RECOMENDADA: 'BS-X.bin' (1 MB / 1048576 B) es la BIOS oficial del periférico Nintendo Satellaview (BS-X Town). Snes9x ejecuta la mayoría de juegos .bs/.sfc directamente, pero BS-X.bin mejora la compatibilidad.",
                    icon = Icons.Default.Gamepad
                ),
                BiosSystemEntry(
                    key = "sufami",
                    dropdownLabel = "🧩 Sufami Turbo",
                    title = "BIOS Bandai Sufami Turbo",
                    info = "🔴 OBLIGATORIA: 'STBIOS.bin' (256 KB / 262144 B) es la BIOS oficial de Bandai Sufami Turbo imprescindible para arrancar los cartuchos .st en Snes9x. Sin este archivo los juegos no arrancarán.",
                    icon = Icons.Default.Gamepad
                ),
                BiosSystemEntry(
                    key = "pcenginecd",
                    dropdownLabel = "💿 PC Engine CD / TurboGrafx-CD",
                    title = "System Card PC Engine CD / TurboGrafx-CD",
                    info = "💿 REQUERIDA PARA DISCOS CD: 'syscard3.pce' (256 KB / 262144 B) es la System Card v3.0 obligatoria para arrancar juegos PC Engine CD / TurboGrafx-CD (.chd, .cue, .ccd, .iso) en Beetle PCE Fast.",
                    icon = Icons.Default.Album
                )
            )
        }

        val currentEntry = biosSystemEntries.getOrElse(biosSystemTab.coerceIn(0, biosSystemEntries.lastIndex)) { biosSystemEntries.first() }
        val currentBiosSystemLabel = currentEntry.dropdownLabel

        // Tarjeta superior responsiva: en horizontal (Anbernic RG557 / S23 landscape) en 2 columnas; en vertical (S23 portrait) apilada
        val systemSelectorBlock = @Composable { blockMod: Modifier ->
            Column(modifier = blockMod, verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(
                    text = "🎯 Sistema / Consola BIOS",
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF88C0D0),
                    fontSize = 11.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Box(modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { expandedBiosSystemDropdown = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(38.dp),
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = Color(0xFF1E222A),
                            contentColor = Color(0xFFECEFF4)
                        ),
                        border = BorderStroke(1.dp, Color(0xFF88C0D0)),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = currentBiosSystemLabel,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFECEFF4),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(
                                Icons.Default.ArrowDropDown,
                                contentDescription = "Seleccionar sistema BIOS",
                                tint = Color(0xFF88C0D0)
                            )
                        }
                    }

                    DropdownMenu(
                        expanded = expandedBiosSystemDropdown,
                        onDismissRequest = { expandedBiosSystemDropdown = false },
                        modifier = Modifier
                            .background(Color(0xFF1E222A))
                            .heightIn(max = 320.dp)
                    ) {
                        biosSystemEntries.forEachIndexed { bIndex, entry ->
                            val isBSelected = biosSystemTab == bIndex
                            DropdownMenuItem(
                                text = {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = entry.dropdownLabel,
                                            fontSize = 12.sp,
                                            fontWeight = if (isBSelected) FontWeight.Bold else FontWeight.Normal,
                                            color = if (isBSelected) Color(0xFF88C0D0) else Color(0xFFECEFF4)
                                        )
                                        if (isBSelected) {
                                            Icon(
                                                imageVector = Icons.Default.Check,
                                                contentDescription = null,
                                                tint = Color(0xFFA3BE8C),
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                    }
                                },
                                onClick = {
                                    biosSystemTab = bIndex
                                    expandedBiosSystemDropdown = false
                                }
                            )
                        }
                    }
                }
            }
        }

        val languageSelectorBlock = @Composable { blockMod: Modifier ->
            Column(modifier = blockMod, verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.Language,
                        contentDescription = null,
                        tint = Color(0xFF88C0D0),
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        "Idioma del Sistema / BIOS",
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFECEFF4),
                        fontSize = 11.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Box(modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { expandedBiosLangDropdown = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(38.dp),
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = Color(0xFF1E222A),
                            contentColor = Color(0xFFECEFF4)
                        ),
                        border = BorderStroke(1.dp, Color(0xFF4C566A)),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                currentBiosLangLabel,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(Icons.Default.ArrowDropDown, contentDescription = null, tint = Color(0xFF88C0D0))
                        }
                    }
                    DropdownMenu(
                        expanded = expandedBiosLangDropdown,
                        onDismissRequest = { expandedBiosLangDropdown = false },
                        modifier = Modifier.background(Color(0xFF2E3440))
                    ) {
                        biosLanguages.forEach { (code, label) ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = label,
                                        color = if (code.equals(currentBiosLangCode, ignoreCase = true)) Color(0xFF88C0D0) else Color(0xFFD8DEE9),
                                        fontWeight = if (code.equals(currentBiosLangCode, ignoreCase = true)) FontWeight.Bold else FontWeight.Normal,
                                        fontSize = 12.sp
                                    )
                                },
                                onClick = {
                                    onSetBiosLanguage(code)
                                    expandedBiosLangDropdown = false
                                }
                            )
                        }
                    }
                }
            }
        }

        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF282C37)),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            if (isLandscape) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    systemSelectorBlock(Modifier.weight(1f))
                    languageSelectorBlock(Modifier.weight(1f))
                }
            } else {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    systemSelectorBlock(Modifier.fillMaxWidth())
                    HorizontalDivider(color = Color(0xFF3B4252), thickness = 0.5.dp)
                    languageSelectorBlock(Modifier.fillMaxWidth())
                }
            }
        }

        val sysKey = currentEntry.key
        val sysTitle = currentEntry.title
        val sysInfo = currentEntry.info
        val sysIcon = currentEntry.icon
        val isSysMandatory = (sysKey == "32x" || sysKey == "pce" || sysKey == "pcenginecd" || sysKey == "supergrafx" || sysKey == "atarilynx" || sysKey == "segacd" || sysKey == "dreamcast" || sysKey == "saturn" || sysKey == "neogeo" || sysKey == "naomi" || sysKey == "naomi2" || sysKey == "atomiswave" || sysKey == "sufami")

        val sysStatus = remember(state.biosStatus, state.biosRefreshKey, biosSystemTab, biosLocalRevision) {
            BiosManager.checkSystemBios(context, sysKey)
        }

        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF282C37)),
            shape = RoundedCornerShape(10.dp)
        ) {
            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val statusLabel = when {
                    sysStatus.isComplete && sysStatus.presentCount == sysStatus.totalCount -> "✓ COMPLETA (${sysStatus.presentCount}/${sysStatus.totalCount})"
                    sysStatus.isComplete -> "✓ OPERATIVO (${sysStatus.presentCount}/${sysStatus.totalCount})"
                    isSysMandatory -> "🔴 REQUERIDAS (${sysStatus.presentCount}/${sysStatus.totalCount})"
                    sysStatus.presentCount > 0 -> "✓ PARCIAL (${sysStatus.presentCount}/${sysStatus.totalCount})"
                    else -> "🟢 OPCIONAL (HLE)"
                }
                val statusColor = if (sysStatus.isComplete) Color(0xFFA3BE8C) else if (isSysMandatory) Color(0xFFBF616A) else if (sysStatus.presentCount > 0) Color(0xFFA3BE8C) else Color(0xFFEBCB8B)
                val statusBadge = @Composable {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = statusColor.copy(alpha = 0.2f),
                        border = BorderStroke(0.5.dp, statusColor.copy(alpha = 0.5f))
                    ) {
                        Text(
                            text = statusLabel,
                            color = statusColor,
                            fontWeight = FontWeight.Bold,
                            fontSize = 9.5.sp,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }
                }

                Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(sysIcon, contentDescription = null, tint = Color(0xFF88C0D0), modifier = Modifier.size(18.dp))
                        Text(
                            text = sysTitle,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.5.sp,
                            color = Color(0xFFECEFF4),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        if (isLandscape) {
                            statusBadge()
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Ruta: ${context.filesDir.absolutePath}/system/",
                            fontSize = 9.sp,
                            color = Color(0xFF81A1C1),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        if (!isLandscape) {
                            Spacer(modifier = Modifier.width(6.dp))
                            statusBadge()
                        }
                    }
                }
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = Color(0xFF1E222A),
                    border = BorderStroke(1.dp, Color(0xFF3B4252)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        sysInfo,
                        fontSize = 10.sp,
                        color = Color(0xFFECEFF4),
                        lineHeight = 14.sp,
                        modifier = Modifier.padding(8.dp)
                    )
                }

                // FastBoot Control for this specific selected system (sysKey)
                val isSysFastBootActive = state.skipBiosBySystem[sysKey] == true || state.skipBiosBySystem[sysKey.lowercase()] == true || state.skipBiosBySystem[sysKey.uppercase()] == true

                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = Color(0xFF1E222A),
                    border = BorderStroke(1.dp, Color(0xFF3B4252)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSetSkipBiosForSystem(sysKey, !isSysFastBootActive) },
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    if (isSysFastBootActive) Icons.Default.Bolt else Icons.Default.PlayArrow,
                                    contentDescription = null,
                                    tint = if (isSysFastBootActive) Color(0xFF00E5FF) else Color(0xFFA3BE8C),
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Column {
                                    Text("⚡ Fast Boot (Omitir BIOS de ${sysKey.uppercase()})", fontWeight = FontWeight.Bold, fontSize = 11.5.sp, color = Color(0xFFECEFF4))
                                    Text(if (isSysFastBootActive) "Omite intro/animación inicial para arranque directo" else "Animación e intro inicial activa", fontSize = 9.5.sp, color = Color(0xFFD8DEE9))
                                }
                            }
                            Switch(
                                checked = isSysFastBootActive,
                                onCheckedChange = { checked -> onSetSkipBiosForSystem(sysKey, checked) },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.White,
                                    checkedTrackColor = Color(0xFF00E5FF),
                                    uncheckedThumbColor = Color(0xFFD8DEE9),
                                    uncheckedTrackColor = Color(0xFF434C5E)
                                )
                            )
                        }


                    }
                }

                if (sysKey == "n3ds") {
                    val n3dsLanguages = listOf(
                        "spanish" to "🇪🇸 Castellano / Español (Por defecto)",
                        "english" to "🇬🇧 Inglés / English",
                        "french" to "🇫🇷 Francés / Français",
                        "german" to "🇩🇪 Alemán / Deutsch",
                        "italian" to "🇮🇹 Italiano / Italiano",
                        "portuguese" to "🇵🇹 Portugués / Português",
                        "dutch" to "🇳🇱 Neerlandés / Nederlands",
                        "russian" to "🇷🇺 Ruso / Русский",
                        "japanese" to "🇯🇵 Japonés / 日本語"
                    )
                    var n3dsLangExpanded by remember { mutableStateOf(false) }
                    val currentN3dsLangCode = state.n3dsLanguage.ifBlank { "spanish" }
                    val currentN3dsLangLabel = n3dsLanguages.firstOrNull { it.first.equals(currentN3dsLangCode, ignoreCase = true) }?.second ?: "🇪🇸 Castellano / Español (Por defecto)"

                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = Color(0xFF1E222A),
                        border = BorderStroke(1.dp, Color(0xFFD32F2F).copy(alpha = 0.6f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Language, contentDescription = null, tint = Color(0xFF88C0D0), modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Column {
                                    Text("🌐 Idioma de Consola Nintendo 3DS", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color(0xFFECEFF4))
                                    Text("Idioma nativo aplicado a los juegos multilingües de Nintendo 3DS (Citra, Azahar y Panda3DS). Por defecto en Castellano.", fontSize = 9.5.sp, color = Color(0xFFD8DEE9))
                                }
                            }
                            Box(modifier = Modifier.fillMaxWidth()) {
                                OutlinedButton(
                                    onClick = { n3dsLangExpanded = true },
                                    modifier = Modifier.fillMaxWidth().testTag("bios_n3ds_language_dropdown_btn"),
                                    shape = RoundedCornerShape(8.dp),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        containerColor = Color(0xFF282C37),
                                        contentColor = Color(0xFFECEFF4)
                                    ),
                                    border = BorderStroke(1.dp, Color(0xFF88C0D0).copy(alpha = 0.7f))
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(currentN3dsLangLabel, fontSize = 11.5.sp, fontWeight = FontWeight.Medium)
                                        Icon(Icons.Default.ArrowDropDown, contentDescription = null, tint = Color(0xFF88C0D0))
                                    }
                                }
                                DropdownMenu(
                                    expanded = n3dsLangExpanded,
                                    onDismissRequest = { n3dsLangExpanded = false },
                                    modifier = Modifier.background(Color(0xFF2E3440))
                                ) {
                                    n3dsLanguages.forEach { (code, label) ->
                                        val isSelected = code.equals(currentN3dsLangCode, ignoreCase = true)
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    text = label,
                                                    color = if (isSelected) Color(0xFF88C0D0) else Color(0xFFECEFF4),
                                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                                    fontSize = 12.sp
                                                )
                                            },
                                            onClick = {
                                                n3dsLangExpanded = false
                                                onSetN3dsLanguage(code)
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (sysKey == "psp") {
                    val pspLanguages = listOf(
                        "spanish" to "🇪🇸 Castellano / Español (Por defecto)",
                        "english" to "🇬🇧 Inglés / English",
                        "french" to "🇫🇷 Francés / Français",
                        "german" to "🇩🇪 Alemán / Deutsch",
                        "italian" to "🇮🇹 Italiano / Italiano",
                        "portuguese" to "🇵🇹 Portugués / Português",
                        "dutch" to "🇳🇱 Neerlandés / Nederlands",
                        "russian" to "🇷🇺 Ruso / Русский",
                        "japanese" to "🇯🇵 Japonés / 日本語"
                    )
                    var pspLangExpanded by remember { mutableStateOf(false) }
                    val currentPspLangCode = state.pspLanguage.ifBlank { "spanish" }
                    val currentPspLangLabel = pspLanguages.firstOrNull { it.first.equals(currentPspLangCode, ignoreCase = true) }?.second ?: "🇪🇸 Castellano / Español (Por defecto)"

                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = Color(0xFF1E222A),
                        border = BorderStroke(1.dp, Color(0xFF1565C0).copy(alpha = 0.6f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Language, contentDescription = null, tint = Color(0xFF88C0D0), modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Column {
                                    Text("🌐 Idioma de Consola Sony PSP", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color(0xFFECEFF4))
                                    Text("Idioma nativo del sistema PSP aplicado a juegos multilingües y diálogos de guardado PPGe. Por defecto en Castellano.", fontSize = 9.5.sp, color = Color(0xFFD8DEE9))
                                }
                            }
                            Box(modifier = Modifier.fillMaxWidth()) {
                                OutlinedButton(
                                    onClick = { pspLangExpanded = true },
                                    modifier = Modifier.fillMaxWidth().testTag("bios_psp_language_dropdown_btn"),
                                    shape = RoundedCornerShape(8.dp),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        containerColor = Color(0xFF282C37),
                                        contentColor = Color(0xFFECEFF4)
                                    ),
                                    border = BorderStroke(1.dp, Color(0xFF88C0D0).copy(alpha = 0.7f))
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(currentPspLangLabel, fontSize = 11.5.sp, fontWeight = FontWeight.Medium)
                                        Icon(Icons.Default.ArrowDropDown, contentDescription = null, tint = Color(0xFF88C0D0))
                                    }
                                }
                                DropdownMenu(
                                    expanded = pspLangExpanded,
                                    onDismissRequest = { pspLangExpanded = false },
                                    modifier = Modifier.background(Color(0xFF2E3440))
                                ) {
                                    pspLanguages.forEach { (code, label) ->
                                        val isSelected = code.equals(currentPspLangCode, ignoreCase = true)
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    text = label,
                                                    color = if (isSelected) Color(0xFF88C0D0) else Color(0xFFECEFF4),
                                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                                    fontSize = 12.sp
                                                )
                                            },
                                            onClick = {
                                                pspLangExpanded = false
                                                onSetPspLanguage(code)
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                val currentActiveBios = if (sysKey in listOf("psx", "ps1", "playstation", "sony_playstation")) {
                    state.selectedPsxBios.ifBlank { "scph5501.bin" }
                } else {
                    ""
                }

                if (sysKey in listOf("psx", "ps1", "playstation", "sony_playstation")) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = Color(0xFF2E3440),
                        border = BorderStroke(1.dp, Color(0xFF4C566A)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = Color(0xFFA3BE8C), modifier = Modifier.size(15.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("BIOS Activa en Emulador:", fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = Color(0xFFECEFF4))
                                }
                                Surface(
                                    shape = RoundedCornerShape(4.dp),
                                    color = Color(0xFFA3BE8C).copy(alpha = 0.2f),
                                    border = BorderStroke(0.5.dp, Color(0xFFA3BE8C))
                                ) {
                                    Text(
                                        text = "⭐ $currentActiveBios",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFFA3BE8C),
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Text(
                                text = "Toca abajo cualquier archivo de BIOS válido para seleccionarlo como activo (ej. scph5501 USA o scph5502 Europa). El emulador lo usará directamente para mostrar la intro oficial.",
                                fontSize = 9.sp,
                                color = Color(0xFFD8DEE9),
                                lineHeight = 12.5.sp
                            )
                        }
                    }
                }

                val renderBiosFileCard = @Composable { info: BiosFileInfo, cardMod: Modifier ->
                    val isThisActive = currentActiveBios.equals(info.fileName, ignoreCase = true)
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (isThisActive) Color(0xFF24303E) else Color(0xFF1E222A),
                        border = BorderStroke(
                            if (isThisActive) 1.dp else 0.75.dp,
                            if (isThisActive) Color(0xFFA3BE8C) else Color(0xFF3B4252)
                        ),
                        modifier = cardMod.clickable(enabled = info.isValidSize) {
                            onSelectActiveBios(sysKey, info.fileName)
                            biosLocalRevision++
                            Toast.makeText(context, "⭐ BIOS activa: ${info.fileName}", Toast.LENGTH_SHORT).show()
                        }
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            // Row 1: Filename (ellipsized cleanly) + Status pill (single line, never wraps)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = info.fileName,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.5.sp,
                                    color = Color(0xFFECEFF4),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Surface(
                                    shape = RoundedCornerShape(4.dp),
                                    color = if (info.isValidSize) Color(0xFFA3BE8C).copy(alpha = 0.2f) else Color(0xFF4C566A).copy(alpha = 0.35f)
                                ) {
                                    Text(
                                        text = when {
                                            info.isValidSize -> "✓ Válido (${formatBiosByteSize(info.actualBytes)})"
                                            info.isPresent -> "⚠️ ${formatBiosByteSize(info.actualBytes)}"
                                            else -> "No instalada"
                                        },
                                        color = if (info.isValidSize) Color(0xFFA3BE8C) else if (info.isPresent) Color(0xFFEBCB8B) else Color(0xFFD8DEE9),
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }

                            // Row 2: Requirement / Active pills + optional Activate button (never squished)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(4.dp),
                                    color = if (info.isMandatory) Color(0xFFBF616A).copy(alpha = 0.2f) else Color(0xFFEBCB8B).copy(alpha = 0.2f),
                                    border = BorderStroke(0.5.dp, if (info.isMandatory) Color(0xFFBF616A) else Color(0xFFEBCB8B))
                                ) {
                                    Text(
                                        text = if (info.isMandatory) "🔴 Requerida" else "🟡 Opcional",
                                        fontSize = 8.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (info.isMandatory) Color(0xFFBF616A) else Color(0xFFEBCB8B),
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                    )
                                }

                                if (isThisActive) {
                                    Surface(
                                        shape = RoundedCornerShape(4.dp),
                                        color = Color(0xFFA3BE8C).copy(alpha = 0.25f),
                                        border = BorderStroke(0.5.dp, Color(0xFFA3BE8C))
                                    ) {
                                        Text(
                                            text = "⭐ ACTIVA",
                                            fontSize = 8.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFFA3BE8C),
                                            maxLines = 1,
                                            softWrap = false,
                                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                        )
                                    }
                                }

                                if (info.expectedBytes > 0L) {
                                    Text(
                                        text = "Esp.: ${formatBiosByteSize(info.expectedBytes)}",
                                        fontSize = 8.5.sp,
                                        color = Color(0xFF81A1C1),
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }

                                Spacer(modifier = Modifier.weight(1f))

                                if (info.isValidSize && !isThisActive && sysKey in listOf("psx", "ps1", "playstation", "sony_playstation", "gba", "gb", "gbc")) {
                                    FilledTonalButton(
                                        onClick = {
                                            onSelectActiveBios(sysKey, info.fileName)
                                            biosLocalRevision++
                                            Toast.makeText(context, "⭐ BIOS activa: ${info.fileName}", Toast.LENGTH_SHORT).show()
                                        },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                        shape = RoundedCornerShape(4.dp),
                                        colors = ButtonDefaults.filledTonalButtonColors(containerColor = Color(0xFF5E81AC).copy(alpha = 0.35f)),
                                        modifier = Modifier.height(24.dp)
                                    ) {
                                        Text("Activar", fontSize = 8.5.sp, color = Color(0xFF88C0D0), fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                                    }
                                }
                            }

                            // Row 3: Concise description
                            Text(
                                text = info.description,
                                fontSize = 9.5.sp,
                                color = Color(0xFF88C0D0),
                                lineHeight = 13.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                if (isLandscape && sysStatus.files.size > 1) {
                    sysStatus.files.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            renderBiosFileCard(pair[0], Modifier.weight(1f))
                            if (pair.size > 1) {
                                renderBiosFileCard(pair[1], Modifier.weight(1f))
                            } else {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                } else {
                    sysStatus.files.forEach { info ->
                        renderBiosFileCard(info, Modifier.fillMaxWidth())
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Button(
                        onClick = { biosFilesPickerLauncher.launch(arrayOf("*/*")) },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF88C0D0)),
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier.weight(1f).heightIn(min = 38.dp),
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, tint = Color(0xFF2E3440), modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = if (isLandscape) "Cargar Archivo(s)" else "Cargar",
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF2E3440),
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                    Button(
                        onClick = { biosFolderPickerLauncher.launch(null) },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF5E81AC)),
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier.weight(1f).heightIn(min = 38.dp),
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Default.FolderOpen, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = if (isLandscape) "Sincronizar Carpeta" else "Sincronizar",
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            biosLocalRevision++
                            onRefreshBiosStatus()
                            val st = BiosManager.checkSystemBios(context, sysKey)
                            val msg = "ℹ️ $sysTitle: ${st.presentCount}/${st.totalCount} BIOS detectadas."
                            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                        },
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier.heightIn(min = 38.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null, tint = Color(0xFF88C0D0), modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(3.dp))
                        Text("Verificar", fontSize = 10.5.sp, color = Color(0xFFECEFF4), maxLines = 1, softWrap = false)
                    }
                }

                // Installed system directory file viewer (root + key BIOS subfolders)
                val installedFiles = remember(state.biosRefreshKey, biosLocalRevision) {
                    val sysDir = File(context.filesDir, "system")
                    if (sysDir.exists() && sysDir.isDirectory) {
                        val collected = mutableListOf<Pair<String, Long>>()
                        fun collectDir(dir: File, prefix: String, depth: Int) {
                            if (depth > 3) return
                            val entries = dir.listFiles() ?: return
                            for (entry in entries) {
                                val entryLower = entry.name.lowercase()
                                if (entry.isDirectory) {
                                    // Skip internal mirror/disabled trees so the list stays concise and readable
                                    if (entryLower == "desactivar" || entryLower == "dolphin-emu" || entryLower == "citra-emu") {
                                        continue
                                    }
                                    val nextPrefix = if (prefix.isEmpty()) entry.name else "$prefix/${entry.name}"
                                    collectDir(entry, nextPrefix, depth + 1)
                                } else if (entry.isFile && !entryLower.endsWith(".binoff")) {
                                    val relPath = if (prefix.isEmpty()) entry.name else "$prefix/${entry.name}"
                                    collected.add(relPath to entry.length())
                                }
                            }
                        }
                        collectDir(sysDir, "", 0)
                        collected.sortedBy { it.first.lowercase() }
                    } else emptyList()
                }

                var isInstalledListExpanded by remember { mutableStateOf(false) }

                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF1E222A)),
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { isInstalledListExpanded = !isInstalledListExpanded }
                                .padding(vertical = 2.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    if (isInstalledListExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                    contentDescription = null,
                                    tint = Color(0xFF88C0D0),
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    "📁 Archivos en system/ (${installedFiles.size})",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF88C0D0),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = Color(0xFF2E3440)
                            ) {
                                Text(
                                    text = if (isInstalledListExpanded) "Ocultar ▲" else "Desplegar ▼",
                                    fontSize = 8.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF81A1C1),
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                )
                            }
                        }

                        if (isInstalledListExpanded) {
                            Spacer(modifier = Modifier.height(4.dp))
                            if (installedFiles.isEmpty()) {
                                Text("No hay archivos en /files/system/", fontSize = 9.sp, color = Color(0xFF4C566A))
                            } else {
                                installedFiles.forEach { (relPath, fileLen) ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            modifier = Modifier.weight(1f),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                Icons.Default.CheckCircle,
                                                contentDescription = null,
                                                tint = Color(0xFFA3BE8C),
                                                modifier = Modifier.size(13.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = "$relPath ($fileLen B)",
                                                fontSize = 9.5.sp,
                                                fontWeight = FontWeight.Normal,
                                                color = Color(0xFFD8DEE9),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "✅ ACTIVA",
                                            fontSize = 8.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFFA3BE8C)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun BiosDialog(
    state: EmulatorState,
    onDismiss: () -> Unit,
    onSetSkipBiosForSystem: (String, Boolean) -> Unit,
    onSelectActiveBios: (String, String) -> Unit,
    onRefreshBiosStatus: () -> Unit,
    onImportBiosFiles: (List<Uri>) -> Unit,
    onSelectBiosFolder: (Uri) -> Unit
) {
    val config = LocalConfiguration.current
    val isLandscape = config.orientation == Configuration.ORIENTATION_LANDSCAPE ||
        config.screenWidthDp > config.screenHeightDp
    val maxListHeight = (config.screenHeightDp * 0.56f).dp.coerceIn(170.dp, 460.dp)

    AlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
        modifier = Modifier
            .fillMaxWidth(if (isLandscape) 0.86f else 0.94f)
            .widthIn(max = 620.dp),
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.Dns,
                        contentDescription = null,
                        tint = Color(0xFF00E5FF),
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Gestión de BIOS",
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp,
                        color = Color(0xFFECEFF4)
                    )
                }
                IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Default.Close, contentDescription = "Cerrar", tint = Color(0xFFD8DEE9))
                }
            }
        },
        text = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = maxListHeight)
                    .verticalScroll(rememberScrollState())
            ) {
                BiosManagementSubTab(
                    state = state,
                    onSetSkipBiosForSystem = onSetSkipBiosForSystem,
                    onSelectActiveBios = onSelectActiveBios,
                    onRefreshBiosStatus = onRefreshBiosStatus,
                    onImportBiosFiles = onImportBiosFiles,
                    onSelectBiosFolder = onSelectBiosFolder
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00E5FF))
            ) {
                Text("Aceptar", color = Color(0xFF1E222A), fontWeight = FontWeight.Bold)
            }
        },
        containerColor = Color(0xFF1E222A),
        shape = RoundedCornerShape(16.dp)
    )
}

private data class BiosSystemEntry(
    val key: String,
    val dropdownLabel: String,
    val title: String,
    val info: String,
    val icon: ImageVector
)
