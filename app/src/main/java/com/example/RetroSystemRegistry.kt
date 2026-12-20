package com.example

import androidx.compose.ui.graphics.Color

/**
 * Representación declarativa de un sistema de emulación en la aplicación.
 * Centralizar esta información permite añadir nuevos sistemas modificando únicamente este registro,
 * evitando tener que buscar y modificar de forma manual decenas de archivos condicionales.
 */
data class RetroSystem(
    val id: String,                         // ID interno (ej. "sega32x")
    val displayName: String,                // Nombre legible (ej. "Sega 32X")
    val emoji: String,                      // Emoji identificativo (ej. "🌟")
    val extensions: List<String>,           // Extensiones soportadas (ej. listOf(".32x", ".bin"))
    val defaultCore: String,                // Archivo del núcleo de RetroArch (ej. "picodrive_libretro_android.so")
    val defaultCoreName: String,            // Nombre amigable del núcleo (ej. "PicoDrive")
    val badgeColorHex: String,              // Color hexadecimal para la tarjeta/badge (ej. "#26A69A")
    val hasBezel: Boolean = true,           // Si soporta bisel/overlay decorativo
    val biosFiles: List<String> = emptyList() // Archivos de BIOS requeridos (si los hay)
) {
    val badgeColor: Color
        get() = Color(android.graphics.Color.parseColor(badgeColorHex))
}

/**
 * Registro único y centralizado de todos los sistemas soportados por la aplicación.
 * Para añadir un nuevo sistema en el futuro, solo tienes que añadir una nueva línea
 * en este listado y la interfaz, el escáner y la configuración se adaptarán dinámicamente.
 */
object RetroSystemRegistry {
    val systems: List<RetroSystem>
        get() = allSystems

    private val allSystems = listOf(
        RetroSystem(
            id = "nes",
            displayName = "Nintendo NES",
            emoji = "🔴",
            extensions = listOf(".nes"),
            defaultCore = "fceumm_libretro_android.so",
            defaultCoreName = "FCEUmm",
            badgeColorHex = "#BF616A"
        ),
        RetroSystem(
            id = "gb",
            displayName = "Nintendo Game Boy",
            emoji = "🎮",
            extensions = listOf(".gb", ".zip"),
            defaultCore = "gambatte_libretro_android.so",
            defaultCoreName = "Gambatte",
            badgeColorHex = "#4C566A"
        ),
        RetroSystem(
            id = "gbc",
            displayName = "Nintendo Game Boy Color",
            emoji = "🌈",
            extensions = listOf(".gbc", ".zip"),
            defaultCore = "gambatte_libretro_android.so",
            defaultCoreName = "Gambatte",
            badgeColorHex = "#EBCB8B"
        ),
        RetroSystem(
            id = "gba",
            displayName = "Nintendo Game Boy Advance",
            emoji = "🟣",
            extensions = listOf(".gba"),
            defaultCore = "mgba_libretro_android.so",
            defaultCoreName = "mGBA",
            badgeColorHex = "#B48EAD"
        ),
        RetroSystem(
            id = "snes",
            displayName = "Super Nintendo (SNES)",
            emoji = "🕹️",
            extensions = listOf(".sfc", ".smc", ".zip"),
            defaultCore = "snes9x2010_libretro_android.so",
            defaultCoreName = "Snes9x 2010",
            badgeColorHex = "#5E81AC"
        ),
        RetroSystem(
            id = "snes_msu1",
            displayName = "SNES MSU-1 (CD Audio/Video)",
            emoji = "📀",
            extensions = listOf(".msu", ".sfc", ".pcm", ".smc", ".zip", ".7z"),
            defaultCore = "snes9x_libretro_android.so",
            defaultCoreName = "Snes9x",
            badgeColorHex = "#88C0D0"
        ),
        RetroSystem(
            id = "satellaview",
            displayName = "Nintendo Satellaview",
            emoji = "📡",
            extensions = listOf(".bs", ".sfc", ".smc", ".zip", ".7z"),
            defaultCore = "snes9x_libretro_android.so",
            defaultCoreName = "Snes9x",
            badgeColorHex = "#7C4DFF",
            biosFiles = listOf("BS-X.bin")
        ),
        RetroSystem(
            id = "sufami",
            displayName = "Sufami Turbo",
            emoji = "🧩",
            extensions = listOf(".st", ".sfc", ".smc", ".zip", ".7z"),
            defaultCore = "snes9x_libretro_android.so",
            defaultCoreName = "Snes9x",
            badgeColorHex = "#FF4081",
            biosFiles = listOf("STBIOS.bin")
        ),
        RetroSystem(
            id = "sms",
            displayName = "Sega Master System",
            emoji = "📟",
            extensions = listOf(".sms", ".zip"),
            defaultCore = "gearsystem_libretro_android.so",
            defaultCoreName = "Gearsystem",
            badgeColorHex = "#88C0D0"
        ),
        RetroSystem(
            id = "sg1000",
            displayName = "Sega SG-1000",
            emoji = "🕹️",
            extensions = listOf(".sg", ".sc", ".sf7", ".mv", ".bin", ".rom", ".zip", ".7z"),
            defaultCore = "gearsystem_libretro_android.so",
            defaultCoreName = "Gearsystem",
            badgeColorHex = "#E06C75"
        ),
        RetroSystem(
            id = "gamegear",
            displayName = "Sega Game Gear",
            emoji = "📺",
            extensions = listOf(".gg", ".zip"),
            defaultCore = "gearsystem_libretro_android.so",
            defaultCoreName = "Gearsystem",
            badgeColorHex = "#A3BE8C"
        ),
        RetroSystem(
            id = "genesis",
            displayName = "Sega Mega Drive",
            emoji = "🌀",
            extensions = listOf(".md", ".smd", ".gen", ".zip", ".chd", ".cue", ".iso"),
            defaultCore = "genesis_plus_gx_libretro_android.so",
            defaultCoreName = "Genesis Plus GX",
            badgeColorHex = "#81A1C1"
        ),
        RetroSystem(
            id = "megadrive_msu",
            displayName = "Mega Drive MSU (CD Audio)",
            emoji = "💿",
            extensions = listOf(".md", ".gen", ".smd", ".sgd", ".68k", ".bin", ".cue", ".ccd", ".chd", ".iso", ".m3u", ".zip", ".7z"),
            defaultCore = "genesis_plus_gx_libretro_android.so",
            defaultCoreName = "Genesis Plus GX",
            badgeColorHex = "#38BDF8"
        ),
        RetroSystem(
            id = "sega32x",
            displayName = "Sega 32X",
            emoji = "🌟",
            extensions = listOf(".32x", ".bin", ".zip", ".7z"),
            defaultCore = "picodrive_libretro_android.so",
            defaultCoreName = "PicoDrive",
            badgeColorHex = "#26A69A",
            biosFiles = listOf("32X_G_BIOS.bin", "32X_M_BIOS.bin", "32X_S_BIOS.bin")
        ),
        RetroSystem(
            id = "segacd",
            displayName = "Sega CD / Mega CD",
            emoji = "💿",
            extensions = listOf(".chd", ".cue", ".iso", ".bin", ".zip", ".7z"),
            defaultCore = "genesis_plus_gx_libretro_android.so",
            defaultCoreName = "Genesis Plus GX",
            badgeColorHex = "#1565C0",
            biosFiles = listOf("bios_CD_U.bin", "bios_CD_E.bin", "bios_CD_J.bin")
        ),
        RetroSystem(
            id = "pce",
            displayName = "PC Engine / TurboGrafx-16",
            emoji = "⚡",
            extensions = listOf(".pce", ".bin", ".zip", ".chd", ".cue", ".ccd", ".tg16"),
            defaultCore = "mednafen_pce_fast_libretro_android.so",
            defaultCoreName = "Beetle PCE Fast",
            badgeColorHex = "#D08770"
        ),
        RetroSystem(
            id = "pcenginecd",
            displayName = "PC Engine CD / TurboGrafx-CD",
            emoji = "💿",
            extensions = listOf(".chd", ".cue", ".ccd", ".toc", ".iso", ".img", ".bin", ".m3u", ".pce", ".zip", ".7z"),
            defaultCore = "mednafen_pce_fast_libretro_android.so",
            defaultCoreName = "Beetle PCE Fast",
            badgeColorHex = "#FF7043",
            biosFiles = listOf("syscard3.pce")
        ),
        RetroSystem(
            id = "supergrafx",
            displayName = "PC Engine SuperGrafx",
            emoji = "🚀",
            extensions = listOf(".sgx", ".bin", ".zip"),
            defaultCore = "mednafen_pce_fast_libretro_android.so",
            defaultCoreName = "Beetle PCE Fast",
            badgeColorHex = "#26A69A"
        ),
        RetroSystem(
            id = "ngp",
            displayName = "Neo Geo Pocket",
            emoji = "💙",
            extensions = listOf(".ngp", ".zip"),
            defaultCore = "mednafen_ngp_libretro_android.so",
            defaultCoreName = "Beetle NeoPop",
            badgeColorHex = "#B48EAD"
        ),
        RetroSystem(
            id = "ngpc",
            displayName = "Neo Geo Pocket Color",
            emoji = "💎",
            extensions = listOf(".ngc", ".zip"),
            defaultCore = "mednafen_ngp_libretro_android.so",
            defaultCoreName = "Beetle NeoPop",
            badgeColorHex = "#BF616A"
        ),
        RetroSystem(
            id = "wonderswan",
            displayName = "Bandai WonderSwan",
            emoji = "🦢",
            extensions = listOf(".ws", ".zip"),
            defaultCore = "mednafen_wswan_libretro_android.so",
            defaultCoreName = "Beetle WonderSwan",
            badgeColorHex = "#8FBCBB"
        ),
        RetroSystem(
            id = "wonderswancolor",
            displayName = "Bandai WonderSwan Color",
            emoji = "🌈",
            extensions = listOf(".wsc", ".zip"),
            defaultCore = "mednafen_wswan_libretro_android.so",
            defaultCoreName = "Beetle WonderSwan",
            badgeColorHex = "#EBCB8B"
        ),
        RetroSystem(
            id = "atari2600",
            displayName = "Atari 2600",
            emoji = "🕹️",
            extensions = listOf(".a26", ".bin", ".rom", ".zip", ".7z"),
            defaultCore = "stella2014_libretro_android.so",
            defaultCoreName = "Stella 2014",
            badgeColorHex = "#D08770"
        ),
        RetroSystem(
            id = "atari5200",
            displayName = "Atari 5200",
            emoji = "💾",
            extensions = listOf(".a52", ".bin", ".rom", ".zip", ".7z"),
            defaultCore = "a5200_libretro_android.so",
            defaultCoreName = "a5200",
            badgeColorHex = "#EBCB8B",
            biosFiles = listOf("5200.rom")
        ),
        RetroSystem(
            id = "atari7800",
            displayName = "Atari 7800",
            emoji = "👾",
            extensions = listOf(".a78", ".bin", ".rom", ".zip", ".7z"),
            defaultCore = "prosystem_libretro_android.so",
            defaultCoreName = "ProSystem",
            badgeColorHex = "#BF616A",
            biosFiles = listOf("7800.rom")
        ),
        RetroSystem(
            id = "lynx",
            displayName = "Atari Lynx",
            emoji = "🐱",
            extensions = listOf(".lnx", ".o", ".zip", ".7z"),
            defaultCore = "handy_libretro_android.so",
            defaultCoreName = "Handy",
            badgeColorHex = "#A3BE8C",
            biosFiles = listOf("lynxboot.img")
        ),
        RetroSystem(
            id = "cps1",
            displayName = "Capcom CPS1",
            emoji = "🕹️",
            extensions = listOf(".zip", ".7z"),
            defaultCore = "fbneo_libretro_android.so",
            defaultCoreName = "FinalBurn Neo",
            badgeColorHex = "#E53935"
        ),
        RetroSystem(
            id = "cps2",
            displayName = "Capcom CPS2",
            emoji = "🎮",
            extensions = listOf(".zip", ".7z"),
            defaultCore = "fbneo_libretro_android.so",
            defaultCoreName = "FinalBurn Neo",
            badgeColorHex = "#1E88E5"
        ),
        RetroSystem(
            id = "cps3",
            displayName = "Capcom CPS3",
            emoji = "💿",
            extensions = listOf(".zip", ".7z"),
            defaultCore = "fbneo_libretro_android.so",
            defaultCoreName = "FinalBurn Neo",
            badgeColorHex = "#8E24AA"
        ),
        RetroSystem(
            id = "n64",
            displayName = "Nintendo 64",
            emoji = "🎮",
            extensions = listOf(".z64", ".n64", ".v64", ".zip", ".7z"),
            defaultCore = "parallel_n64_libretro_android.so",
            defaultCoreName = "ParaLLEl N64",
            badgeColorHex = "#43A047"
        ),
        RetroSystem(
            id = "psx",
            displayName = "Sony PlayStation",
            emoji = "🎮",
            extensions = listOf(".cue", ".bin", ".chd", ".pbp", ".iso", ".img", ".m3u", ".zip", ".7z"),
            defaultCore = "pcsx_rearmed_libretro_android.so",
            defaultCoreName = "PCSX ReARMed",
            badgeColorHex = "#003791"
        ),
        RetroSystem(
            id = "dreamcast",
            displayName = "Sega Dreamcast",
            emoji = "🌀",
            extensions = listOf(".chd", ".gdi", ".cdi", ".cue", ".zip", ".7z"),
            defaultCore = "flycast_libretro_android.so",
            defaultCoreName = "Flycast",
            badgeColorHex = "#1C3B87",
            biosFiles = listOf("dc_boot.bin", "dc_flash.bin")
        ),
        RetroSystem(
            id = "saturn",
            displayName = "Sega Saturn",
            emoji = "🪐",
            extensions = listOf(".chd", ".cue", ".iso", ".bin", ".mdf", ".mds", ".toc", ".zip", ".7z"),
            defaultCore = "yabasanshiro_libretro_android.so",
            defaultCoreName = "YabaSanshiro",
            badgeColorHex = "#673AB7",
            biosFiles = listOf("sega_101.bin", "mpr-17933.bin")
        ),
        RetroSystem(
            id = "nds",
            displayName = "Nintendo DS",
            emoji = "📱",
            extensions = listOf(".nds", ".dsi", ".zip", ".7z"),
            defaultCore = "melonds_libretro_android.so",
            defaultCoreName = "melonDS",
            badgeColorHex = "#0288D1",
            biosFiles = listOf("bios7.bin", "bios9.bin", "firmware.bin")
        ),
        RetroSystem(
            id = "neogeo",
            displayName = "SNK Neo Geo",
            emoji = "🔴",
            extensions = listOf(".zip", ".7z", ".neo"),
            defaultCore = "fbneo_libretro_android.so",
            defaultCoreName = "FinalBurn Neo",
            badgeColorHex = "#D32F2F",
            biosFiles = listOf("neogeo.zip")
        ),
        RetroSystem(
            id = "neogeocd",
            displayName = "SNK Neo Geo CD",
            emoji = "💿",
            extensions = listOf(".chd", ".cue", ".ccd", ".iso"),
            defaultCore = "neocd_libretro_android.so",
            defaultCoreName = "NeoCD",
            badgeColorHex = "#C2185B",
            biosFiles = listOf("neocd.zip", "neocd.bin", "uni-bioscd.rom")
        ),
        RetroSystem(
            id = "naomi",
            displayName = "Sega NAOMI",
            emoji = "🕹️",
            extensions = listOf(".zip", ".7z", ".chd", ".lst", ".bin", ".dat"),
            defaultCore = "flycast_libretro_android.so",
            defaultCoreName = "Flycast",
            badgeColorHex = "#00897B",
            biosFiles = listOf("naomi.zip", "naomi2.zip", "hod2bios.zip", "f355bios.zip", "f355dlx.zip", "airlbios.zip")
        ),
        RetroSystem(
            id = "naomi2",
            displayName = "Sega NAOMI 2",
            emoji = "🏎️",
            extensions = listOf(".zip", ".7z", ".chd", ".lst", ".bin", ".dat"),
            defaultCore = "flycast_libretro_android.so",
            defaultCoreName = "Flycast",
            badgeColorHex = "#00ACC1",
            biosFiles = listOf("naomi2.zip", "naomi.zip")
        ),
        RetroSystem(
            id = "atomiswave",
            displayName = "Sammy Atomiswave",
            emoji = "⚡",
            extensions = listOf(".zip", ".7z", ".chd", ".lst", ".bin", ".dat"),
            defaultCore = "flycast_libretro_android.so",
            defaultCoreName = "Flycast",
            badgeColorHex = "#FB8C00",
            biosFiles = listOf("awbios.zip")
        ),
        RetroSystem(
            id = "gc",
            displayName = "Nintendo GameCube",
            emoji = "🟣",
            extensions = listOf(".iso", ".rvz", ".gcz", ".ciso", ".gcm", ".dol", ".elf", ".wia", ".m3u"),
            defaultCore = "dolphin_libretro_android.so",
            defaultCoreName = "Dolphin",
            badgeColorHex = "#6A1B9A",
            biosFiles = listOf("GC/USA/IPL.bin", "GC/EUR/IPL.bin", "GC/JAP/IPL.bin")
        ),
        RetroSystem(
            id = "gchd",
            displayName = "Nintendo GameCube HD",
            emoji = "✨",
            extensions = listOf(".gchd", ".zip", ".7z", ".iso", ".rvz", ".gcz", ".ciso", ".gcm"),
            defaultCore = "dolphin_libretro_android.so",
            defaultCoreName = "Dolphin HD",
            badgeColorHex = "#8E24AA",
            biosFiles = listOf("GC/USA/IPL.bin", "GC/EUR/IPL.bin", "GC/JAP/IPL.bin")
        ),
        RetroSystem(
            id = "triforce",
            displayName = "Sega Triforce",
            emoji = "🔱",
            extensions = listOf(".iso", ".rvz", ".gcz", ".ciso", ".gcm", ".dol", ".elf", ".wia", ".m3u", ".zip", ".7z"),
            defaultCore = "dolphin_libretro_android.so",
            defaultCoreName = "Dolphin Triforce",
            badgeColorHex = "#1E88E5",
            biosFiles = listOf("Triforce/segaboot.gcm")
        ),
        RetroSystem(
            id = "wii",
            displayName = "Nintendo Wii",
            emoji = "🤍",
            extensions = listOf(".iso", ".rvz", ".wbfs", ".gcz", ".ciso", ".wad", ".wia", ".dol", ".elf", ".m3u"),
            defaultCore = "dolphin_libretro_android.so",
            defaultCoreName = "Dolphin",
            badgeColorHex = "#0097A7",
            biosFiles = emptyList()
        ),
        RetroSystem(
            id = "n3ds",
            displayName = "Nintendo 3DS",
            emoji = "🕹️",
            extensions = listOf(".3ds", ".cia", ".cxi", ".cci", ".app", ".3dsx", ".axf", ".zip", ".7z"),
            defaultCore = "citra_libretro_android.so",
            defaultCoreName = "Citra",
            badgeColorHex = "#D32F2F",
            biosFiles = listOf("aes_keys.txt", "seeddb.bin", "boot9.bin", "boot11.bin")
        ),
        RetroSystem(
            id = "psp",
            displayName = "Sony PSP",
            emoji = "🎮",
            extensions = listOf(".iso", ".cso", ".pbp", ".chd", ".elf", ".prx", ".zip", ".7z"),
            defaultCore = "ppsspp_libretro_android.so",
            defaultCoreName = "PPSSPP",
            badgeColorHex = "#1565C0",
            biosFiles = listOf("ppge_atlas.zim")
        ),
    )

    /**
     * Busca un sistema por su identificador.
     */
    fun getSystemById(id: String): RetroSystem? {
        return systems.find { it.id.equals(id, ignoreCase = true) }
    }
}
