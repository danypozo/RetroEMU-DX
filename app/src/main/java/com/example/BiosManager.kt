package com.example

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import androidx.documentfile.provider.DocumentFile
import java.io.File

data class BiosFileInfo(
    val fileName: String,
    val expectedBytes: Long,
    val description: String,
    val isPresent: Boolean,
    val actualBytes: Long = 0L,
    val isValidSize: Boolean = isPresent && (expectedBytes <= 0L || actualBytes == expectedBytes),
    val isMandatory: Boolean = true,
    val aliases: List<String> = emptyList(),
    val currentPhysicalName: String = fileName
)

data class BiosStatus(
    val isComplete: Boolean,
    val files: List<BiosFileInfo>,
    val presentCount: Int,
    val totalCount: Int = files.size
) {
    val missingFiles: List<String>
        get() = files.filter { !it.isValidSize }.map { "${it.fileName} (${it.expectedBytes} B - ${it.description})" }
}

object BiosManager {
    private const val TAG = "BiosManager"
    @Volatile
    private var defaultBiosLinksEnsured = false

    const val BIOS_G = "32X_G_BIOS.BIN"
    const val BIOS_G_LOWER = "32x_g_bios.bin"
    const val SIZE_G = 256L

    const val BIOS_M = "32X_M_BIOS.BIN"
    const val BIOS_M_LOWER = "32x_m_bios.bin"
    const val SIZE_M = 2048L

    const val BIOS_S = "32X_S_BIOS.BIN"
    const val BIOS_S_LOWER = "32x_s_bios.bin"
    const val SIZE_S = 1024L

    fun getSystemDir(context: Context): File {
        val dir = File(context.filesDir, "system")
        if (!dir.exists()) {
            dir.mkdirs()
        }
        return dir
    }

    fun getSavesDir(context: Context): File {
        val dir = File(context.filesDir, "saves")
        if (!dir.exists()) {
            dir.mkdirs()
        }
        return dir
    }

    /**
     * Returns candidate subfolder names inside /system/ or user BIOS folder for a given system.
     */
    fun getSystemSubfolders(systemType: String): List<String> {
        return when (systemType.lowercase().trim()) {
            "nds", "nintendods", "nintendo_ds", "nintendo ds", "ds" -> listOf("nds", "nintendo_ds", "ds")
            "3ds", "n3ds", "nintendo3ds", "nintendo_3ds", "nintendo 3ds" -> listOf("3ds", "n3ds", "Citra/sysdata", "citra-emu/sysdata", "sysdata")
            "gba", "gameboyadvance", "game_boy_advance" -> listOf("gba", "gameboy_advance")
            "gb", "gameboy", "game_boy" -> listOf("gb", "gameboy")
            "gbc", "gameboycolor", "game_boy_color" -> listOf("gbc", "gameboy_color")
            "nes", "fds", "nintendo", "famicom" -> listOf("nes", "fds", "famicom")
            "snes", "super_nintendo", "sfc", "snes_msu1", "msu1" -> listOf("snes", "sfc")
            "satellaview", "bsx", "bs-x", "bs_x" -> listOf("satellaview", "bsx", "snes", "sfc")
            "sufami", "sufamiturbo", "sufami_turbo", "sufami-turbo" -> listOf("sufami", "sufamiturbo", "snes", "sfc")
            "mastersystem", "sms", "sega_master_system" -> listOf("mastersystem", "sms")
            "gamegear", "gg", "sega_game_gear" -> listOf("gamegear", "gg")
            "megadrive", "genesis", "md", "gen", "sega_genesis", "sega_megadrive" -> listOf("megadrive", "genesis", "md")
            "32x", "sega32x", "sega_32x" -> listOf("32x", "sega32x")
            "segacd", "sega_cd", "megacd", "mega_cd", "scd", "mcd" -> listOf("segacd", "megacd", "scd")
            "pcenginecd", "pcecd", "pce_cd", "pce-cd", "tgcd", "tg-cd", "turbografxcd" -> listOf("pcenginecd", "pcecd", "pce", "turbografx", "pcengine")
            "pce", "pc_engine", "tg16", "turbografx", "supergrafx", "sgx" -> listOf("pce", "turbografx", "pcengine")
            "ngp", "neo_geo_pocket", "ngpc", "neo_geo_pocket_color" -> listOf("ngp", "ngpc", "neogeopocket")
            "ws", "wswan", "wonderswan", "wsc", "wswanc", "wonderswancolor", "wswan_color" -> listOf("wonderswan", "ws", "wsc")
            "atari5200", "a5200", "a52", "5200" -> listOf("atari5200", "5200")
            "atari7800", "a7800", "a78", "7800" -> listOf("atari7800", "7800")
            "atarilynx", "lynx", "atari_lynx" -> listOf("lynx", "atarilynx")
            "n64", "nintendo64", "nintendo_64" -> listOf("n64", "64dd")
            "psx", "playstation", "ps1", "sony_playstation" -> listOf("psx", "ps1", "playstation")
            "saturn", "sega_saturn", "segasaturn" -> listOf("saturn", "sega_saturn")
            "dreamcast", "sega_dreamcast", "segadreamcast", "dc" -> listOf("dc", "dreamcast")
            "neogeo", "neo_geo", "snk_neogeo", "aes", "mvs" -> listOf("neogeo", "fbneo")
            "neogeocd", "neocd", "neo_geo_cd", "snk_neogeocd" -> listOf("neocd", "neogeocd", "fbneo")
            "naomi", "sega_naomi", "seganaomi" -> listOf("dc", "naomi", "mame", "fbneo")
            "naomi2", "sega_naomi2", "sega_naomi_2", "seganaomi2" -> listOf("dc", "naomi2", "naomi", "mame", "fbneo")
            "atomiswave", "sammy_atomiswave", "awave" -> listOf("dc", "atomiswave", "mame", "fbneo")
            "gc", "gamecube", "nintendo_gamecube", "gchd", "gamecubehd", "gamecube_hd" -> listOf("dolphin-emu", "gc", "gamecube")
            "wii", "nintendo_wii" -> listOf("dolphin-emu", "wii")
            "triforce", "sega_triforce", "sega-triforce" -> listOf("triforce", "Triforce", "dolphin-emu", "dolphin-emu/Sys/Triforce", "dolphin-emu/User/Triforce")
            "psp", "sony_psp", "sony psp", "playstationportable", "playstation_portable", "ppsspp" -> listOf("PPSSPP", "PPSSPP/assets", "psp")
            else -> listOf(systemType.lowercase().trim())
        }
    }

    /**
     * Checks if all 3 Sega 32X BIOS binaries exist in context.filesDir/system/ (or 32x/ subfolder).
     * Accepts both uppercase and lowercase names.
     */
    fun checkBiosStatus(context: Context): BiosStatus {
        val sysDir = getSystemDir(context)
        val sub32x = File(sysDir, "32x")

        val gFile = File(sysDir, BIOS_G).takeIf { it.exists() && it.length() == SIZE_G }
            ?: File(sysDir, BIOS_G_LOWER).takeIf { it.exists() && it.length() == SIZE_G }
            ?: File(sub32x, BIOS_G).takeIf { it.exists() && it.length() == SIZE_G }
            ?: File(sub32x, BIOS_G_LOWER).takeIf { it.exists() && it.length() == SIZE_G }
            ?: File(sysDir, BIOS_G).takeIf { it.exists() }
            ?: File(sysDir, BIOS_G_LOWER).takeIf { it.exists() }
            ?: File(sub32x, BIOS_G).takeIf { it.exists() }
            ?: File(sub32x, BIOS_G_LOWER).takeIf { it.exists() }

        val mFile = File(sysDir, BIOS_M).takeIf { it.exists() && it.length() == SIZE_M }
            ?: File(sysDir, BIOS_M_LOWER).takeIf { it.exists() && it.length() == SIZE_M }
            ?: File(sub32x, BIOS_M).takeIf { it.exists() && it.length() == SIZE_M }
            ?: File(sub32x, BIOS_M_LOWER).takeIf { it.exists() && it.length() == SIZE_M }
            ?: File(sysDir, BIOS_M).takeIf { it.exists() }
            ?: File(sysDir, BIOS_M_LOWER).takeIf { it.exists() }
            ?: File(sub32x, BIOS_M).takeIf { it.exists() }
            ?: File(sub32x, BIOS_M_LOWER).takeIf { it.exists() }

        val sFile = File(sysDir, BIOS_S).takeIf { it.exists() && it.length() == SIZE_S }
            ?: File(sysDir, BIOS_S_LOWER).takeIf { it.exists() && it.length() == SIZE_S }
            ?: File(sub32x, BIOS_S).takeIf { it.exists() && it.length() == SIZE_S }
            ?: File(sub32x, BIOS_S_LOWER).takeIf { it.exists() && it.length() == SIZE_S }
            ?: File(sysDir, BIOS_S).takeIf { it.exists() }
            ?: File(sysDir, BIOS_S_LOWER).takeIf { it.exists() }
            ?: File(sub32x, BIOS_S).takeIf { it.exists() }
            ?: File(sub32x, BIOS_S_LOWER).takeIf { it.exists() }

        val gInfo = BiosFileInfo(
            fileName = BIOS_G,
            expectedBytes = SIZE_G,
            description = "Genesis 68000 BIOS",
            isPresent = gFile != null,
            actualBytes = gFile?.length() ?: 0L,
            isValidSize = gFile != null && gFile.length() == SIZE_G,
            isMandatory = true
        )

        val mInfo = BiosFileInfo(
            fileName = BIOS_M,
            expectedBytes = SIZE_M,
            description = "Master SH-2 BIOS",
            isPresent = mFile != null,
            actualBytes = mFile?.length() ?: 0L,
            isValidSize = mFile != null && mFile.length() == SIZE_M,
            isMandatory = true
        )

        val sInfo = BiosFileInfo(
            fileName = BIOS_S,
            expectedBytes = SIZE_S,
            description = "Slave SH-2 BIOS",
            isPresent = sFile != null,
            actualBytes = sFile?.length() ?: 0L,
            isValidSize = sFile != null && sFile.length() == SIZE_S,
            isMandatory = true
        )

        val list = listOf(gInfo, mInfo, sInfo)
        val validCount = list.count { it.isValidSize }
        return BiosStatus(
            isComplete = validCount == 3,
            files = list,
            presentCount = validCount,
            totalCount = 3
        )
    }

    /**
     * Checks BIOS files status for any supported console or handheld system,
     * searching both root /system/ and system subfolders (/system/nds/, /system/gba/, etc.).
     */
    fun checkSystemBios(context: Context, systemType: String): BiosStatus {
        val sysDir = getSystemDir(context)

        // System-specific definitions: (Primary Name, Expected Bytes, Description, isMandatory, Aliases)
        val targets: List<BiosDefinition> = when (systemType.lowercase()) {
            "gb", "gameboy", "game_boy" -> listOf(
                BiosDefinition("gb_bios.bin", 256L, "Game Boy DMG Boot ROM / BIOS (Animación Nintendo)", false, listOf("dmg_boot.bin", "gb_boot.bin", "dmg.bin", "dmg0.bin", "dmg_rom.bin"))
            )
            "gbc", "gameboycolor", "game_boy_color" -> listOf(
                BiosDefinition("gbc_bios.bin", 2048L, "Game Boy Color Boot ROM / BIOS (Paletas DMG/GBC)", false, listOf("gbc_boot.bin", "gbc.bin", "gbc_rom.bin"))
            )
            "gba", "gameboyadvance", "game_boy_advance" -> listOf(
                BiosDefinition("gba_bios.bin", 16384L, "Game Boy Advance Official BIOS", false, listOf("gbabios.bin", "gba.bin", "BIOSGBA.ROM", "biosgba.rom"))
            )
            "nes", "fds", "nintendo" -> listOf(
                BiosDefinition("disksys.rom", 8192L, "Famicom Disk System BIOS", false, listOf("fds.rom", "DISKSYS.ROM"))
            )
            "snes", "super_nintendo" -> listOf(
                BiosDefinition("BS-X.bin", 1048576L, "Satellaview BS-X BIOS", false, listOf("bs-x.bin", "BS-X.rom", "bsx.bin")),
                BiosDefinition("ST0010.bin", 53248L, "Seta ST0010 DSP Firmware", false, listOf("st0010.bin", "ST-0010.bin")),
                BiosDefinition("cx4.bin", 16384L, "Capcom Cx4 DSP (Mega Man X2/X3)", false, listOf("CX4.bin", "cx4.rom")),
                BiosDefinition("dsp1.bin", 8192L, "Nintendo DSP-1 Firmware (Mario Kart)", false, listOf("DSP1.bin", "dsp1b.bin", "dsp1.rom"))
            )
            "snes_msu1", "msu1" -> listOf(
                BiosDefinition("cx4.bin", 16384L, "Capcom Cx4 DSP (Mega Man X2/X3)", false, listOf("CX4.bin", "cx4.rom")),
                BiosDefinition("dsp1.bin", 8192L, "Nintendo DSP-1 Firmware (Mario Kart)", false, listOf("DSP1.bin", "dsp1b.bin", "dsp1.rom")),
                BiosDefinition("BS-X.bin", 1048576L, "Satellaview BS-X BIOS", false, listOf("bs-x.bin", "BS-X.rom", "bsx.bin"))
            )
            "satellaview", "bsx", "bs-x", "bs_x" -> listOf(
                BiosDefinition("BS-X.bin", 1048576L, "Nintendo Satellaview BS-X Town BIOS (1 MB)", false, listOf("bs-x.bin", "BS-X.rom", "bsx.bin", "bs-x.sfc", "BS-X.sfc"))
            )
            "sufami", "sufamiturbo", "sufami_turbo", "sufami-turbo" -> listOf(
                BiosDefinition("STBIOS.bin", 262144L, "Bandai Sufami Turbo BIOS (256 KB - Obligatoria)", true, listOf("stbios.bin", "STBIOS.BIN", "sufami.bin", "st_bios.bin", "STBIOS.sfc", "stbios.sfc"))
            )
            "mastersystem", "sms", "sega_master_system" -> listOf(
                BiosDefinition("bios_E.sms", 8192L, "Master System BIOS Europa (v1.3)", false, listOf("bios_e.sms", "bios.sms", "bios_M3.sms", "sms.boot.rom", "sms_bios.sms")),
                BiosDefinition("bios_U.sms", 8192L, "Master System BIOS USA (v1.3/Alex Kidd)", false, listOf("bios_u.sms", "sms1.rom")),
                BiosDefinition("bios_J.sms", 8192L, "Master System BIOS Japón (FM Sound)", false, listOf("bios_j.sms"))
            )
            "gamegear", "gg", "sega_game_gear" -> listOf(
                BiosDefinition("bios.gg", 1024L, "Sega Game Gear Boot ROM / Logo", false, listOf("gg_bios.bin", "gamegear_bios.gg", "gg_boot.bin", "bios_GG.sms"))
            )
            "megadrive", "genesis", "md", "gen", "sega_genesis", "sega_megadrive" -> listOf(
                BiosDefinition("bios_MD.bin", 2048L, "Mega Drive / Genesis TMSS Boot ROM", false, listOf("bios_md.bin", "bios_GEN.bin", "bios_gen.bin", "tmss.md", "megadrive_bios.bin", "genesis_bios.bin", "tmss.bin"))
            )
            "32x", "sega32x", "sega_32x" -> listOf(
                BiosDefinition(BIOS_G, SIZE_G, "Genesis 68000 BIOS", true, listOf(BIOS_G_LOWER, "32xg_bios.bin")),
                BiosDefinition(BIOS_M, SIZE_M, "Master SH-2 BIOS", true, listOf(BIOS_M_LOWER, "32xm_bios.bin")),
                BiosDefinition(BIOS_S, SIZE_S, "Slave SH-2 BIOS", true, listOf(BIOS_S_LOWER, "32xs_bios.bin"))
            )
            "segacd", "sega_cd", "megacd", "mega_cd", "scd", "mcd" -> listOf(
                BiosDefinition("bios_CD_U.bin", 131072L, "Sega CD BIOS USA (v2.00)", true, listOf("bios_cd_u.bin", "BIOS_CD_U.BIN", "us_scd1_9210.bin", "us_scd2_9306.bin", "us_scd2_9303.bin", "segacd_usa.bin")),
                BiosDefinition("bios_CD_E.bin", 131072L, "Mega CD BIOS Europa (v2.00)", true, listOf("bios_cd_e.bin", "BIOS_CD_E.BIN", "eu_mcd1_9210.bin", "eu_mcd2_9303.bin", "eu_mcd2_9306.bin", "megacd_eu.bin")),
                BiosDefinition("bios_CD_J.bin", 131072L, "Mega CD BIOS Japón (v1.00)", true, listOf("bios_cd_j.bin", "BIOS_CD_J.BIN", "jp_mcd1_9112.bin", "jp_mcd2_9212.bin", "megacd_jp.bin"))
            )
            "pcenginecd", "pcecd", "pce_cd", "pce-cd", "tgcd", "tg-cd", "turbografxcd" -> listOf(
                BiosDefinition("syscard3.pce", 262144L, "PC Engine CD / TurboGrafx-CD System Card v3.0", true, listOf("syscard30.pce", "SYSCARD3.PCE", "syscard3.bin")),
                BiosDefinition("syscard2.pce", 262144L, "PC Engine CD System Card v2.0", false, listOf("syscard20.pce", "SYSCARD2.PCE")),
                BiosDefinition("syscard1.pce", 262144L, "PC Engine CD System Card v1.0", false, listOf("syscard10.pce", "SYSCARD1.PCE"))
            )
            "pce", "pc_engine", "tg16", "turbografx" -> listOf(
                BiosDefinition("syscard3.pce", 262144L, "PC Engine CD System Card v3.0", false, listOf("syscard30.pce", "SYSCARD3.PCE", "syscard3.bin")),
                BiosDefinition("syscard2.pce", 262144L, "PC Engine CD System Card v2.0", false, listOf("syscard20.pce", "SYSCARD2.PCE")),
                BiosDefinition("syscard1.pce", 262144L, "PC Engine CD System Card v1.0", false, listOf("syscard10.pce", "SYSCARD1.PCE"))
            )
            "supergrafx", "sgx" -> listOf(
                BiosDefinition("syscard3.pce", 262144L, "SuperGrafx CD System Card v3.0", false, listOf("syscard30.pce", "SYSCARD3.PCE", "syscard3.bin"))
            )
            "ngp", "neo_geo_pocket" -> listOf(
                BiosDefinition("npbios.bin", 65536L, "Neo Geo Pocket Boot ROM", false, listOf("NPBIOS.BIN", "ngp_bios.bin"))
            )
            "ngpc", "neo_geo_pocket_color" -> listOf(
                BiosDefinition("npbios.bin", 65536L, "Neo Geo Pocket Color Boot ROM", false, listOf("NPBIOS.BIN", "ngp_bios.bin"))
            )
            "ws", "wswan", "wonderswan" -> listOf(
                BiosDefinition("wonder.bin", 4096L, "WonderSwan Boot ROM (4 KB / 8 KB)", false, listOf("WONDER.BIN", "ws_bios.bin"))
            )
            "wsc", "wswanc", "wonderswancolor", "wswan_color" -> listOf(
                BiosDefinition("wonder.bin", 4096L, "WonderSwan Color Boot ROM (4 KB / 8 KB)", false, listOf("WONDER.BIN", "ws_bios.bin"))
            )
            "atari2600", "a2600", "a26", "2600" -> {
                return BiosStatus(isComplete = true, files = emptyList(), presentCount = 0)
            }
            "atari5200", "a5200", "a52", "5200" -> listOf(
                BiosDefinition("5200.rom", 2048L, "Atari 5200 OS / BIOS ROM", false, listOf("5200.bin", "ATARI5200.ROM", "atari5200.rom", "a5200.rom"))
            )
            "atari7800", "a7800", "a78", "7800" -> listOf(
                BiosDefinition("7800 BIOS (U).rom", 4096L, "Atari 7800 Official BIOS", false, listOf("7800.rom", "7800.bin", "7800_bios.bin", "prosystem.rom", "7800_bios.rom"))
            )
            "atarilynx", "lynx", "atari_lynx" -> listOf(
                BiosDefinition("lynxboot.img", 512L, "Atari Lynx Boot ROM (Handy / Beetle Lynx)", true, listOf("lynxboot.bin", "lynx.rom", "lynx_boot.img", "LYNXBOOT.IMG"))
            )
            "cps1", "cps2", "cps3", "capcom_cps1", "capcom_cps2", "capcom_cps3" -> {
                return BiosStatus(isComplete = true, files = emptyList(), presentCount = 0)
            }
            "n64", "nintendo64", "nintendo_64" -> listOf(
                BiosDefinition("64DD_IPL_US.bin", 4194304L, "Nintendo 64DD IPL BIOS (Opcional)", false, listOf("64DD_IPL_JP.bin", "64dd_ipl_us.bin", "64dd_ipl_jp.bin"))
            )
            "psx", "playstation", "ps1", "sony_playstation" -> listOf(
                BiosDefinition("scph5501.bin", 524288L, "PlayStation USA BIOS v3.0 (NTSC-U / SwanStation & PCSX)", false, listOf("scph1001.bin", "scph7001.bin", "SCPH5501.BIN", "SCPH1001.BIN", "SCPH7001.BIN", "psxonpsp660.bin")),
                BiosDefinition("scph5502.bin", 524288L, "PlayStation Europa BIOS v3.0 (PAL)", false, listOf("scph7502.bin", "scph1002.bin", "SCPH5502.BIN", "SCPH7502.BIN")),
                BiosDefinition("scph5500.bin", 524288L, "PlayStation Japón BIOS v3.0 (NTSC-J)", false, listOf("scph1000.bin", "scph7000.bin", "SCPH5500.BIN"))
            )
            "saturn", "sega_saturn", "segasaturn" -> listOf(
                BiosDefinition("sega_101.bin", 524288L, "Sega Saturn BIOS NTSC-J/U (v1.01)", false, listOf("saturn_bios.bin", "SEGA_101.BIN", "sega101.bin")),
                BiosDefinition("mpr-17933.bin", 524288L, "Sega Saturn BIOS PAL Europa", false, listOf("MPR-17933.BIN", "mpr17933.bin"))
            )
            "dreamcast", "sega_dreamcast", "segadreamcast", "dc" -> listOf(
                BiosDefinition("dc_boot.bin", 2097152L, "Sega Dreamcast Boot ROM (Flycast / Animación 3D)", true, listOf("DC_BOOT.BIN", "dc/dc_boot.bin", "boot.bin", "BOOT.BIN", "dc/boot.bin")),
                BiosDefinition("dc_flash.bin", 131072L, "Sega Dreamcast Flash NVRAM (Ajustes y Región)", false, listOf("DC_FLASH.BIN", "dc/dc_flash.bin", "dc_nvmem.bin", "DC_NVMEM.BIN", "dc/dc_nvmem.bin", "nvmem.bin", "flash.bin"))
            )
            "nds", "nintendods", "nintendo_ds", "nintendo ds", "ds" -> listOf(
                BiosDefinition("bios7.bin", 16384L, "ARM7 BIOS (melonDS / DeSmuME)", false, listOf("bios7.rom", "BIOS7.BIN", "arm7.bin", "nds_bios_arm7.bin", "biosnds7.rom", "biosnds7.bin", "nds/bios7.bin")),
                BiosDefinition("bios9.bin", 4096L, "ARM9 BIOS (melonDS / DeSmuME)", false, listOf("bios9.rom", "BIOS9.BIN", "arm9.bin", "nds_bios_arm9.bin", "biosnds9.rom", "biosnds9.bin", "nds/bios9.bin")),
                BiosDefinition("firmware.bin", 262144L, "Firmware NDS (Ajustes de usuario / Intro)", false, listOf("firmware.rom", "FIRMWARE.BIN", "nds_firmware.bin", "firmware_nds.bin", "nds/firmware.bin"))
            )
            "3ds", "n3ds", "nintendo3ds", "nintendo_3ds", "nintendo 3ds" -> listOf(
                BiosDefinition("aes_keys.txt", 0L, "🔑 Claves AES de Desencriptación 3DS (Citra sysdata/aes_keys.txt)", false, listOf("AES_KEYS.TXT", "3ds/aes_keys.txt", "n3ds/aes_keys.txt", "Citra/sysdata/aes_keys.txt", "citra-emu/sysdata/aes_keys.txt", "sysdata/aes_keys.txt")),
                BiosDefinition("seeddb.bin", 0L, "🌱 Base de Datos de Semillas Criptográficas 3DS (seeddb.bin)", false, listOf("SEEDDB.BIN", "3ds/seeddb.bin", "n3ds/seeddb.bin", "Citra/sysdata/seeddb.bin", "citra-emu/sysdata/seeddb.bin", "sysdata/seeddb.bin")),
                BiosDefinition("boot9.bin", 65536L, "🕹️ Nintendo 3DS ARM9 BootROM (Opcional - boot9.bin 64 KB)", false, listOf("BOOT9.BIN", "3ds/boot9.bin", "n3ds/boot9.bin", "Citra/sysdata/boot9.bin", "citra-emu/sysdata/boot9.bin", "sysdata/boot9.bin")),
                BiosDefinition("boot11.bin", 65536L, "🕹️ Nintendo 3DS ARM11 BootROM (Opcional - boot11.bin 64 KB)", false, listOf("BOOT11.BIN", "3ds/boot11.bin", "n3ds/boot11.bin", "Citra/sysdata/boot11.bin", "citra-emu/sysdata/boot11.bin", "sysdata/boot11.bin"))
            )
            "neogeo", "neo_geo", "snk_neogeo", "aes", "mvs" -> listOf(
                BiosDefinition("neogeo.zip", 1000L, "SNK Neo Geo MVS/AES BIOS Pack (neogeo.zip)", true, listOf("NEOGEO.ZIP", "neogeo.7z", "neogeo/neogeo.zip", "fbneo/neogeo.zip"))
            )
            "neogeocd", "neocd", "neo_geo_cd", "snk_neogeocd" -> listOf(
                BiosDefinition("neocd.zip", 1000L, "SNK Neo Geo CD BIOS (neocd.zip / neocd.bin / uni-bioscd.rom)", false, listOf("NEOCD.ZIP", "neocdz.zip", "NEOCDZ.ZIP", "neocd.bin", "neocd_f.rom", "neocd_z.rom", "uni-bioscd.rom", "top-sp1.bin", "front-sp1.bin", "000-lo.lo", "neocd/neocd.zip", "neocd/neocd.bin", "neocd/uni-bioscd.rom", "fbneo/neocd.zip", "fbneo/neocdz.zip"))
            )
            "naomi", "sega_naomi", "seganaomi", "naomi1" -> listOf(
                BiosDefinition("naomi.zip", 1000L, "Sega NAOMI BIOS Pack (Flycast: system/dc/naomi.zip)", true, listOf("NAOMI.ZIP", "dc/naomi.zip", "naomi/naomi.zip", "epr-21576h.ic27", "epr-21576g.ic27")),
                BiosDefinition("hod2bios.zip", 1000L, "House of the Dead 2 BIOS (Opcional: hod2bios.zip)", false, listOf("HOD2BIOS.ZIP", "dc/hod2bios.zip")),
                BiosDefinition("f355bios.zip", 1000L, "Ferrari F355 Challenge BIOS (Opcional: f355bios.zip / f355dlx.zip)", false, listOf("F355BIOS.ZIP", "f355dlx.zip", "dc/f355bios.zip", "dc/f355dlx.zip"))
            )
            "naomi2", "sega_naomi2", "sega_naomi_2", "seganaomi2" -> listOf(
                BiosDefinition("naomi2.zip", 1000L, "Sega NAOMI 2 BIOS Pack (Flycast: system/dc/naomi2.zip)", true, listOf("NAOMI2.ZIP", "dc/naomi2.zip", "naomi/naomi2.zip", "naomi2/naomi2.zip")),
                BiosDefinition("naomi.zip", 1000L, "Sega NAOMI Base BIOS (Opcional / Compartida: system/dc/naomi.zip)", false, listOf("NAOMI.ZIP", "dc/naomi.zip", "naomi/naomi.zip"))
            )
            "atomiswave", "sammy_atomiswave", "awave", "sammyatomiswave" -> listOf(
                BiosDefinition("awbios.zip", 1000L, "Sammy Atomiswave BIOS Pack (Flycast: system/dc/awbios.zip)", true, listOf("AWBIOS.ZIP", "dc/awbios.zip", "atomiswave/awbios.zip", "bios.ic23_l"))
            )
            "gc", "gamecube", "nintendo_gamecube", "gchd", "gamecubehd", "gamecube_hd" -> listOf(
                BiosDefinition(
                    "GC/USA/IPL.bin",
                    2097152L,
                    "🇺🇸 GameCube BIOS USA (NTSC-U - Intro del Cubo)",
                    false,
                    listOf("IPL_USA.bin", "ipl_usa.bin", "IPL_US.bin", "ipl_us.bin", "gc_ipl_usa.bin", "dolphin-emu/Sys/GC/USA/IPL.bin", "dolphin-emu/User/GC/USA/IPL.bin", "USA/IPL.bin")
                ),
                BiosDefinition(
                    "GC/EUR/IPL.bin",
                    2097152L,
                    "🇪🇺 GameCube BIOS Europa (PAL - Intro del Cubo)",
                    false,
                    listOf("IPL_EUR.bin", "ipl_eur.bin", "IPL_PAL.bin", "ipl_pal.bin", "IPL_EU.bin", "ipl_eu.bin", "gc_ipl_eur.bin", "gc_ipl_pal.bin", "dolphin-emu/Sys/GC/EUR/IPL.bin", "dolphin-emu/User/GC/EUR/IPL.bin", "EUR/IPL.bin", "PAL/IPL.bin")
                ),
                BiosDefinition(
                    "GC/JAP/IPL.bin",
                    2097152L,
                    "🇯🇵 GameCube BIOS Japón (NTSC-J - Intro del Cubo)",
                    false,
                    listOf("IPL_JAP.bin", "ipl_jap.bin", "IPL_JP.bin", "ipl_jp.bin", "gc_ipl_jap.bin", "gc_ipl_jp.bin", "dolphin-emu/Sys/GC/JAP/IPL.bin", "dolphin-emu/User/GC/JAP/IPL.bin", "JAP/IPL.bin", "JP/IPL.bin")
                )
            )
            "wii", "nintendo_wii" -> {
                return BiosStatus(isComplete = true, files = emptyList(), presentCount = 0)
            }
            "triforce", "sega_triforce", "sega-triforce" -> {
                ensureTriforceBiosIntroExtracted(context)
                listOf(
                    BiosDefinition(
                        "Triforce/triforce_bios_intro.mp4",
                        0L,
                        "🎬 Intro Oficial BIOS Sega Triforce (Integrada - Desactivable con Skip BIOS)",
                        false,
                        listOf("triforce_bios_intro.mp4", "Triforce/triforce_bios_intro.mp4", "triforce/triforce_bios_intro.mp4", "triforce_intro.mp4")
                    ),
                    BiosDefinition(
                        "Triforce/segaboot.gcm",
                        0L,
                        "🔱 Sega Triforce Boot GCM (Opcional - Menú Test Arcade)",
                        false,
                        listOf("segaboot.gcm", "SEGABOOT.GCM", "Triforce/segaboot.gcm", "triforce/segaboot.gcm", "dolphin-emu/Sys/Triforce/segaboot.gcm", "dolphin-emu/User/Triforce/segaboot.gcm")
                    ),
                BiosDefinition(
                    "Triforce/tribackup_GKPJ6E.bin",
                    0L,
                    "🏎️ NVRAM Mario Kart Arcade GP 1 (Opcional - tribackup_GKPJ6E.bin)",
                    false,
                    listOf("tribackup_GKPJ6E.bin", "Triforce/tribackup_GKPJ6E.bin", "triforce/tribackup_GKPJ6E.bin", "dolphin-emu/Sys/Triforce/tribackup_GKPJ6E.bin", "dolphin-emu/User/Triforce/tribackup_GKPJ6E.bin")
                ),
                BiosDefinition(
                    "Triforce/tribackup_GNLJ82.bin",
                    0L,
                    "🏎️ NVRAM Mario Kart Arcade GP 2 (Opcional - tribackup_GNLJ82.bin)",
                    false,
                    listOf("tribackup_GNLJ82.bin", "Triforce/tribackup_GNLJ82.bin", "triforce/tribackup_GNLJ82.bin", "dolphin-emu/Sys/Triforce/tribackup_GNLJ82.bin", "dolphin-emu/User/Triforce/tribackup_GNLJ82.bin")
                ),
                BiosDefinition(
                    "Triforce/tribackup_GGGE6E.bin",
                    0L,
                    "🚀 NVRAM F-Zero AX (Opcional - tribackup_GGGE6E.bin)",
                    false,
                    listOf("tribackup_GGGE6E.bin", "Triforce/tribackup_GGGE6E.bin", "triforce/tribackup_GGGE6E.bin", "dolphin-emu/Sys/Triforce/tribackup_GGGE6E.bin", "dolphin-emu/User/Triforce/tribackup_GGGE6E.bin")
                ),
                    BiosDefinition(
                        "Triforce/tridimm_GGGE6E.bin",
                        0L,
                        "💿 DIMM F-Zero AX (Opcional - tridimm_GGGE6E.bin)",
                        false,
                        listOf("tridimm_GGGE6E.bin", "Triforce/tridimm_GGGE6E.bin", "triforce/tridimm_GGGE6E.bin", "dolphin-emu/Sys/Triforce/tridimm_GGGE6E.bin", "dolphin-emu/User/Triforce/tridimm_GGGE6E.bin")
                    )
                )
            }
            "psp", "sony_psp", "sony psp", "playstationportable", "playstation_portable", "ppsspp" -> {
                ensurePspBiosIntroExtracted(context)
                ensurePspAssetsExtracted(context)
                listOf(
                    BiosDefinition(
                        "PPSSPP/psp_bios_intro.mp4",
                        0L,
                        "🎬 Intro Oficial BIOS Sony PSP (Integrada - Desactivable con Skip BIOS)",
                        false,
                        listOf("psp_bios_intro.mp4", "PPSSPP/psp_bios_intro.mp4", "psp/psp_bios_intro.mp4", "psp_intro.mp4")
                    ),
                    BiosDefinition(
                        "PPSSPP/ppge_atlas.zim",
                        0L,
                        "🎮 Recursos Oficiales PPSSPP (Integrados - PPGe Save Dialogs y Fuentes PGF)",
                        false,
                        listOf("ppge_atlas.zim", "PPSSPP/ppge_atlas.zim", "PPSSPP/assets/ppge_atlas.zim", "psp/ppge_atlas.zim")
                    )
                )
            }
            else -> emptyList()
        }

        if (targets.isEmpty()) {
            return checkBiosStatus(context)
        }

        val subFolderDirs = getSystemSubfolders(systemType).map { File(sysDir, it) }
        val extraSubDirs = sysDir.listFiles()?.filter { it.isDirectory && it.name != "desactivar" } ?: emptyList()
        val allSearchDirs = (listOf(sysDir, File(sysDir, "dc"), File(context.filesDir, "saves")) + subFolderDirs + extraSubDirs).distinctBy { it.absolutePath }

        fun findInDirs(candidateName: String): File? {
            for (dir in allSearchDirs) {
                if (!dir.exists()) continue
                val found = File(dir, candidateName).takeIf { it.exists() }
                    ?: File(dir, candidateName.lowercase()).takeIf { it.exists() }
                    ?: File(dir, candidateName.uppercase()).takeIf { it.exists() }
                if (found != null) return found
            }
            return null
        }

        val fileInfos = targets.map { def ->
            val expectedSize = def.expectedBytes
            val desc = def.description

            // Check primary name first across sysDir and all system subfolders (and .binoff variants)
            var matchedFile = findInDirs(def.primaryName)

            // If not found, check aliases across sysDir and all system subfolders
            if (matchedFile == null) {
                for (alias in def.aliases) {
                    val af = findInDirs(alias)
                    if (af != null) {
                        matchedFile = af
                        break
                    }
                }
            }

            // If still not found and this is one of the 3 GameCube regional IPLs, check if a generic IPL.bin exists in /system/ whose header/CRC matches this region
            if (matchedFile == null && def.primaryName.startsWith("GC/") && def.primaryName.endsWith("/IPL.bin")) {
                val targetRegion = def.primaryName.substringAfter("GC/").substringBefore("/IPL.bin") // "USA", "EUR", or "JAP"
                val genericCandidates = listOf("IPL.bin", "ipl.bin", "gc_ipl.bin", "GC_IPL.BIN").map { File(sysDir, it) }
                for (cand in genericCandidates) {
                    if (cand.exists() && cand.length() == 2097152L) {
                        val detectedReg = detectGameCubeIplRegionFromFile(cand)
                        if (detectedReg == targetRegion) {
                            matchedFile = cand
                            break
                        }
                    }
                }
            }

            // If found in a subfolder (e.g. /system/nds/bios7.bin), ensure it is also mirrored to /system/<primaryName>
            if (matchedFile != null) {
                val rootTarget = File(sysDir, def.primaryName)
                if (!rootTarget.exists() && matchedFile.absolutePath != rootTarget.absolutePath) {
                    try {
                        rootTarget.parentFile?.mkdirs()
                        matchedFile.copyTo(rootTarget, overwrite = false)
                        rootTarget.setReadable(true, false)
                    } catch (_: Exception) {}
                }
            }

            val exists = matchedFile != null
            val actualBytes = matchedFile?.length() ?: 0L

            val isSizeOk = when {
                !exists -> false
                def.primaryName == "gbc_bios.bin" -> actualBytes == 2048L || actualBytes == 2304L
                def.primaryName == "wonder.bin" -> actualBytes == 4096L || actualBytes == 8192L
                def.primaryName == "bios.gg" -> actualBytes in 1024L..65536L
                def.primaryName.startsWith("bios_") && def.primaryName.endsWith(".sms") -> actualBytes in 8192L..262144L
                def.primaryName == "BS-X.bin" -> actualBytes == 1048576L || actualBytes == 524288L
                def.primaryName == "dc_boot.bin" -> actualBytes in 1048576L..4194304L
                def.primaryName == "dc_flash.bin" -> actualBytes in 65536L..262144L
                def.primaryName == "neogeo.zip" || def.primaryName == "neocd.zip" ||
                def.primaryName == "naomi.zip" || def.primaryName == "naomi2.zip" ||
                def.primaryName == "awbios.zip" || def.primaryName == "hod2bios.zip" ||
                def.primaryName == "f355bios.zip" -> actualBytes > 1000L
                def.primaryName == "STBIOS.bin" -> actualBytes == 262144L || actualBytes == 262656L
                expectedSize <= 0L -> actualBytes > 0L
                else -> actualBytes == expectedSize
            }

            val physicalName = if (def.primaryName.contains('/')) def.primaryName else (matchedFile?.name ?: def.primaryName)

            BiosFileInfo(
                fileName = def.primaryName,
                expectedBytes = expectedSize,
                description = desc,
                isPresent = exists,
                actualBytes = actualBytes,
                isValidSize = exists && isSizeOk,
                isMandatory = def.isMandatory,
                aliases = def.aliases,
                currentPhysicalName = physicalName
            )
        }

        val validCount = fileInfos.count { it.isValidSize }
        val presentCount = fileInfos.count { it.isPresent }
        val isComplete = if (fileInfos.any { it.isMandatory }) {
            fileInfos.filter { it.isMandatory }.all { it.isValidSize }
        } else if (systemType.lowercase() in listOf("triforce", "sega_triforce", "sega-triforce", "psp", "sony_psp", "sony psp", "playstationportable", "playstation_portable", "ppsspp")) {
            true
        } else {
            validCount > 0
        }

        return BiosStatus(
            isComplete = isComplete,
            files = fileInfos,
            presentCount = presentCount,
            totalCount = fileInfos.size
        )
    }

    private data class BiosDefinition(
        val primaryName: String,
        val expectedBytes: Long,
        val description: String,
        val isMandatory: Boolean = false,
        val aliases: List<String> = emptyList()
    )

    /**
     * Checks whether a 2 MB file is a genuine GameCube IPL BIOS candidate,
     * explicitly excluding Sega Triforce (.gcm / segaboot), Dreamcast, and other consoles.
     */
    private fun isGameCubeIplCandidate(
        fileName: String,
        fileSizeBytes: Long,
        parentPathHint: String = "",
        isSingleFileImport: Boolean = false
    ): Boolean {
        if (fileSizeBytes != 2097152L) return false
        val lower = fileName.lowercase().trim()
        val baseName = lower.substringBeforeLast('.')
        val ext = lower.substringAfterLast('.', "")
        val parentLower = parentPathHint.lowercase()
        val parentSegments = parentLower.split('/', '\\').filter { it.isNotBlank() }

        // Never treat Sega Triforce (.gcm / segaboot), Dreamcast, Saturn, PSX, or archives as GameCube IPL
        if (ext == "gcm" || ext == "mp4" || ext == "zip" || ext == "7z" || ext == "ini" || ext == "txt") return false
        if (baseName.contains("segaboot") || baseName.contains("triforce") ||
            baseName.contains("dc_boot") || baseName.contains("dc_bios") ||
            baseName.contains("dreamcast") || baseName.contains("saturn") ||
            baseName.contains("naomi") || baseName.contains("scph")) {
            return false
        }
        if (parentSegments.any { seg ->
                seg.contains("triforce") || seg.contains("dreamcast") || seg == "dc" ||
                seg == "saturn" || seg == "psx" || seg == "ps1" || seg == "nds" ||
                seg == "3ds" || seg == "naomi" || seg == "atomiswave"
            }) {
            return false
        }

        val parentHintsGc = parentSegments.any { seg ->
            seg == "gc" || seg == "ngc" || seg.contains("gamecube") || seg.contains("dolphin")
        }
        val nameHintsGc = baseName.contains("ipl") ||
            baseName.contains("gamecube") ||
            baseName.startsWith("gc_") ||
            baseName.startsWith("gc-") ||
            baseName == "gc" ||
            baseName.contains("ngc")

        if (nameHintsGc) return true
        if (parentHintsGc && (ext == "bin" || ext == "rom") && !baseName.contains("boot")) return true
        if (isSingleFileImport && ext == "bin" && !baseName.contains("dc_") && !baseName.contains("boot")) return true
        return false
    }

    /**
     * Map of recognizable incoming filenames / aliases to their target names and aliases to install.
     */
    private fun getBiosTargetSpecs(
        fileName: String,
        fileSizeBytes: Long,
        parentPathHint: String = ""
    ): List<Pair<String, Boolean>> {
        val lower = fileName.lowercase().trim()
        val ext = lower.substringAfterLast('.', "")
        val parentLower = parentPathHint.lowercase()
        val parentSegments = parentLower.split('/', '\\').filter { it.isNotBlank() }

        // Ignore legacy NO$GBA key.cfg file
        if (lower == "key.cfg") return emptyList()

        val parentIsTriforce = parentSegments.any { it.contains("triforce") }
        val parentIsDreamcast = parentSegments.any { it == "dc" || it.contains("dreamcast") || it.contains("flycast") }
        val parentIsOtherNonDcConsole = !parentIsDreamcast && parentSegments.any { seg ->
            seg.contains("triforce") || seg == "gc" || seg == "ngc" || seg.contains("gamecube") ||
            seg.contains("dolphin") || seg.contains("saturn") || seg == "psx" || seg == "ps1" ||
            seg.contains("playstation") || seg == "nds" || seg == "ds" || seg == "3ds" ||
            seg == "n3ds" || seg.contains("citra") || seg.contains("segacd") || seg.contains("megacd") ||
            seg == "scd" || seg == "mcd" || seg == "32x" || seg == "gba" || seg == "gbc" ||
            seg == "gb" || seg == "snes" || seg == "nes" || seg == "lynx" || seg.contains("atari") ||
            seg == "pce" || seg.contains("pcengine") || seg == "neogeo" || seg == "neocd" ||
            seg == "psp" || seg == "ppsspp"
        }
        val parentIsOtherNonScdConsole = parentSegments.any { seg ->
            seg.contains("triforce") || seg == "dc" || seg.contains("dreamcast") || seg == "gc" ||
            seg == "ngc" || seg.contains("gamecube") || seg.contains("dolphin") || seg.contains("saturn") ||
            seg == "psx" || seg == "ps1" || seg.contains("playstation") || seg == "nds" || seg == "ds" ||
            seg == "3ds" || seg == "n3ds" || seg.contains("citra") || seg == "32x" || seg == "gba" ||
            seg == "gbc" || seg == "gb" || seg == "snes" || seg == "nes" || seg == "lynx" ||
            seg.contains("atari") || seg == "pce" || seg.contains("pcengine") || seg == "neogeo" ||
            seg == "neocd" || seg == "psp" || seg == "ppsspp"
        }

        return when {
            // Sega Triforce Boot Intro Video, Boot GCM, and AM-Baseboard NVRAM/DIMM files
            // (Evaluated BEFORE fuzzy Dreamcast/Sega CD rules so segaboot.gcm is never hijacked)
            lower == "triforce_bios_intro.mp4" || lower == "triforce_intro.mp4" || (lower.contains("triforce") && lower.endsWith(".mp4")) -> {
                listOf("Triforce/triforce_bios_intro.mp4" to true)
            }
            lower == "segaboot.gcm" || lower == "segaboot.bin" || lower == "triforce_bios.bin" ||
                (parentIsTriforce && ext == "gcm" && fileSizeBytes in 1..16_777_216L) -> {
                listOf(
                    "Triforce/segaboot.gcm" to true,
                    "segaboot.gcm" to false,
                    "dolphin-emu/Sys/Triforce/segaboot.gcm" to false,
                    "dolphin-emu/User/Triforce/segaboot.gcm" to false
                )
            }
            (lower.startsWith("tribackup") || lower.startsWith("tridimm") || lower.startsWith("tricard") ||
                lower == "triextra.bin" || lower == "trinetcfg.bin" || lower == "trinetctrl.bin" ||
                (lower.startsWith("backup_") && lower.endsWith(".bin"))) && fileSizeBytes in 1..16_777_216L -> {
                val cleanTriName = File(fileName).name
                listOf(
                    "Triforce/$cleanTriName" to true,
                    "dolphin-emu/Sys/Triforce/$cleanTriName" to false,
                    "dolphin-emu/User/Triforce/$cleanTriName" to false
                )
            }

            // Nintendo DS (melonDS / DeSmuME)
            lower == "bios7.bin" || lower == "bios7.rom" || lower == "nds_bios_arm7.bin" || lower == "biosnds7.rom" || lower == "biosnds7.bin" || lower == "arm7.bin" -> {
                listOf("bios7.bin" to true, "nds/bios7.bin" to false)
            }
            lower == "bios9.bin" || lower == "bios9.rom" || lower == "nds_bios_arm9.bin" || lower == "biosnds9.rom" || lower == "biosnds9.bin" || lower == "arm9.bin" -> {
                listOf("bios9.bin" to true, "nds/bios9.bin" to false)
            }
            lower == "firmware.bin" || lower == "firmware.rom" || lower == "nds_firmware.bin" || lower == "firmware_nds.bin" -> {
                listOf("firmware.bin" to true, "nds/firmware.bin" to false)
            }

            // Nintendo 3DS (Citra / Azahar sysdata)
            lower == "aes_keys.txt" || lower == "3ds_aes_keys.txt" || (lower.contains("aes_keys") && lower.endsWith(".txt")) -> {
                listOf(
                    "aes_keys.txt" to true,
                    "Citra/sysdata/aes_keys.txt" to true,
                    "citra-emu/sysdata/aes_keys.txt" to false,
                    "sysdata/aes_keys.txt" to false,
                    "3ds/aes_keys.txt" to false,
                    "n3ds/aes_keys.txt" to false
                )
            }
            lower == "seeddb.bin" || lower == "3ds_seeddb.bin" || (lower.contains("seeddb") && lower.endsWith(".bin")) -> {
                listOf(
                    "seeddb.bin" to true,
                    "Citra/sysdata/seeddb.bin" to true,
                    "citra-emu/sysdata/seeddb.bin" to false,
                    "sysdata/seeddb.bin" to false,
                    "3ds/seeddb.bin" to false,
                    "n3ds/seeddb.bin" to false
                )
            }
            lower == "boot9.bin" || lower == "3ds_boot9.bin" || (lower.contains("boot9") && lower.endsWith(".bin")) -> {
                listOf(
                    "boot9.bin" to true,
                    "Citra/sysdata/boot9.bin" to true,
                    "citra-emu/sysdata/boot9.bin" to false,
                    "sysdata/boot9.bin" to false,
                    "3ds/boot9.bin" to false,
                    "n3ds/boot9.bin" to false
                )
            }
            lower == "boot11.bin" || lower == "3ds_boot11.bin" || (lower.contains("boot11") && lower.endsWith(".bin")) -> {
                listOf(
                    "boot11.bin" to true,
                    "Citra/sysdata/boot11.bin" to true,
                    "citra-emu/sysdata/boot11.bin" to false,
                    "sysdata/boot11.bin" to false,
                    "3ds/boot11.bin" to false,
                    "n3ds/boot11.bin" to false
                )
            }

            // Sega Dreamcast Boot ROM (2 MB / ~2,097,152 bytes)
            lower == "dc_boot.bin" || lower == "dc/dc_boot.bin" || lower == "dc_boot.rom" ||
            lower == "dc_bios.bin" || lower == "dc/dc_bios.bin" ||
            (lower == "boot.bin" && !parentIsOtherNonDcConsole) ||
            ((ext == "bin" || ext == "rom") && !parentIsOtherNonDcConsole &&
                fileSizeBytes in 1048576L..4194304L &&
                (lower.contains("dc_boot") || lower.contains("dc_bios") || lower.contains("dreamcast") ||
                    (lower.contains("boot") && !lower.contains("lynx") && !lower.contains("segaboot") &&
                        !lower.contains("triforce") && !lower.contains("boot9") && !lower.contains("boot11") &&
                        !lower.contains("saturn") && !lower.contains("ipl") && !lower.contains("gamecube") &&
                        !lower.contains("scph")))) -> {
                listOf("dc_boot.bin" to true, "dc/dc_boot.bin" to true)
            }

            // Sega Dreamcast Flash NVRAM (128 KB / ~131,072 bytes)
            lower == "dc_flash.bin" || lower == "dc/dc_flash.bin" || lower == "dc_nvmem.bin" || lower == "dc/dc_nvmem.bin" ||
            ((lower == "nvmem.bin" || lower == "flash.bin") && !parentIsOtherNonDcConsole) ||
            ((ext == "bin" || ext == "rom") && !parentIsOtherNonDcConsole &&
                fileSizeBytes in 65536L..262144L &&
                (lower.contains("dc_flash") || lower.contains("dcflash") || lower.contains("nvmem") ||
                    (lower.contains("flash") && !lower.contains("firmware")))) -> {
                listOf("dc_flash.bin" to true, "dc/dc_flash.bin" to true, "dc_nvmem.bin" to false, "dc/dc_nvmem.bin" to false)
            }

            // Game Boy DMG (gb_bios.bin, dmg_boot.bin, gb_boot.bin) - 256 bytes
            lower == "gb_bios.bin" || lower == "dmg_boot.bin" || lower == "gb_boot.bin" ||
            lower == "dmg.bin" || lower == "dmg0.bin" || lower == "dmg_rom.bin" || lower == "gbbios.bin" -> {
                listOf(
                    "gb_bios.bin" to true,
                    "dmg_boot.bin" to true,
                    "gb_boot.bin" to false,
                    "dmg.bin" to false,
                    "gb/gb_bios.bin" to false
                )
            }

            // Game Boy Color (gbc_bios.bin, gbc_boot.bin, gbc.bin) - 2048 or 2304 bytes
            lower == "gbc_bios.bin" || lower == "gbc_boot.bin" || lower == "gbc.bin" ||
            lower == "gbc_rom.bin" || lower == "gbcbios.bin" -> {
                listOf(
                    "gbc_bios.bin" to true,
                    "gbc_boot.bin" to true,
                    "gbc.bin" to false,
                    "gbc/gbc_bios.bin" to false
                )
            }

            // Game Boy Advance - 16384 bytes (including BIOSGBA.ROM from NO$GBA packs)
            lower == "gba_bios.bin" || lower == "gbabios.bin" || lower == "gba.bin" || lower == "biosgba.rom" -> {
                listOf(
                    "gba_bios.bin" to true,
                    "gbabios.bin" to false,
                    "gba/gba_bios.bin" to false
                )
            }

            // Sega Game Gear - 1024 to 65536 bytes
            lower == "bios.gg" || lower == "gamegear_bios.gg" || lower == "gg_bios.bin" ||
            lower == "gg_boot.bin" || lower == "bios_gg.sms" || lower == "gg.bin" -> {
                listOf(
                    "bios.gg" to true,
                    "gg_bios.bin" to false,
                    "gamegear_bios.gg" to false,
                    "bios_GG.sms" to false,
                    "gamegear/bios.gg" to false
                )
            }

            // Sega Master System - 8 KB to 256 KB
            lower == "bios_e.sms" || lower == "bios_m3.sms" || lower == "sms_bios.sms" || lower == "sms.boot.rom" -> {
                listOf(
                    "bios_E.sms" to true,
                    "bios.sms" to false,
                    "bios_M3.sms" to false,
                    "mastersystem/bios_E.sms" to false
                )
            }
            lower == "bios_u.sms" || lower == "sms1.rom" -> {
                listOf(
                    "bios_U.sms" to true,
                    "bios.sms" to false,
                    "mastersystem/bios_U.sms" to false
                )
            }
            lower == "bios_j.sms" -> {
                listOf(
                    "bios_J.sms" to true,
                    "mastersystem/bios_J.sms" to false
                )
            }
            lower == "bios.sms" -> {
                listOf(
                    "bios.sms" to true,
                    "bios_E.sms" to false,
                    "bios_U.sms" to false,
                    "mastersystem/bios.sms" to false
                )
            }

            // Sega Mega Drive / Genesis TMSS - 2048 bytes
            lower == "bios_md.bin" || lower == "bios_gen.bin" || lower == "tmss.md" ||
            lower == "megadrive_bios.bin" || lower == "genesis_bios.bin" || lower == "tmss.bin" -> {
                listOf(
                    "bios_MD.bin" to true,
                    "bios_GEN.bin" to true,
                    "tmss.md" to true,
                    "megadrive_bios.bin" to false,
                    "megadrive/bios_MD.bin" to false
                )
            }

            // Sega 32X
            lower == "32x_g_bios.bin" || lower == "32xg_bios.bin" || lower == "32x_g.bin" -> {
                listOf(BIOS_G to true, BIOS_G_LOWER to true, "32x/$BIOS_G" to false)
            }
            lower == "32x_m_bios.bin" || lower == "32xm_bios.bin" || lower == "32x_m.bin" -> {
                listOf(BIOS_M to true, BIOS_M_LOWER to true, "32x/$BIOS_M" to false)
            }
            lower == "32x_s_bios.bin" || lower == "32xs_bios.bin" || lower == "32x_s.bin" -> {
                listOf(BIOS_S to true, BIOS_S_LOWER to true, "32x/$BIOS_S" to false)
            }

            // Sega CD / Mega CD - 131072 bytes (128 KB)
            lower == "bios_cd_e.bin" || lower == "eu_mcd1_9210.bin" || lower == "eu_mcd2_9303.bin" || lower == "eu_mcd2_9306.bin" || lower == "megacd_eu.bin" || lower == "scd_e.bin" ||
                (!parentIsOtherNonScdConsole && (ext == "bin" || ext == "rom") && fileSizeBytes == 131072L &&
                    !lower.contains("firmware") && !lower.contains("flash") && !lower.contains("nvmem") &&
                    (lower.contains("eu") || lower.contains("pal") || lower.contains("eur"))) -> {
                listOf("bios_CD_E.bin" to true, "eu_mcd1_9210.bin" to true, "bios_cd_e.bin" to false, "megacd_eu.bin" to false, "segacd/bios_CD_E.bin" to false)
            }
            lower == "bios_cd_u.bin" || lower == "us_scd1_9210.bin" || lower == "us_scd2_9306.bin" || lower == "us_scd2_9303.bin" || lower == "segacd_usa.bin" || lower == "scd_u.bin" ||
                (!parentIsOtherNonScdConsole && (ext == "bin" || ext == "rom") && fileSizeBytes == 131072L &&
                    !lower.contains("firmware") && !lower.contains("flash") && !lower.contains("nvmem") &&
                    (lower.contains("us") || lower.contains("usa") || lower.contains("ntsc_u") || lower.contains("ntsc-u"))) -> {
                listOf("bios_CD_U.bin" to true, "us_scd1_9210.bin" to true, "bios_cd_u.bin" to false, "segacd_usa.bin" to false, "segacd/bios_CD_U.bin" to false)
            }
            lower == "bios_cd_j.bin" || lower == "jp_mcd1_9112.bin" || lower == "jp_mcd2_9212.bin" || lower == "megacd_jp.bin" || lower == "scd_j.bin" ||
                (!parentIsOtherNonScdConsole && (ext == "bin" || ext == "rom") && fileSizeBytes == 131072L &&
                    !lower.contains("firmware") && !lower.contains("flash") && !lower.contains("nvmem") &&
                    (lower.contains("jp") || lower.contains("jap") || lower.contains("ntsc_j") || lower.contains("ntsc-j"))) -> {
                listOf("bios_CD_J.bin" to true, "jp_mcd1_9112.bin" to true, "bios_cd_j.bin" to false, "megacd_jp.bin" to false, "segacd/bios_CD_J.bin" to false)
            }
            !parentIsOtherNonScdConsole && (ext == "bin" || ext == "rom") && fileSizeBytes == 131072L &&
                (lower.contains("sega_cd") || lower.contains("megacd") || lower.contains("segacd") || lower.contains("mcd") || lower.contains("scd") || lower.contains("cd_")) -> {
                listOf("bios_CD_U.bin" to true, "bios_CD_E.bin" to true, "bios_CD_J.bin" to true, "us_scd1_9210.bin" to false, "eu_mcd1_9210.bin" to false, "jp_mcd1_9112.bin" to false, "segacd/bios_CD_U.bin" to false)
            }

            // NES / FDS - 8192 bytes
            lower == "disksys.rom" || lower == "fds.rom" || lower == "disksys.bin" -> {
                listOf("disksys.rom" to true, "nes/disksys.rom" to false)
            }

            // Super Nintendo / Satellaview / Sufami Turbo
            lower == "bs-x.bin" || lower == "bsx.bin" || lower == "bs-x.rom" || lower == "bs-x.sfc" -> listOf("BS-X.bin" to true, "snes/BS-X.bin" to false, "satellaview/BS-X.bin" to false)
            lower == "stbios.bin" || lower == "sufami.bin" || lower == "st_bios.bin" || lower == "stbios.sfc" -> listOf("STBIOS.bin" to true, "stbios.bin" to false, "snes/STBIOS.bin" to false, "sufami/STBIOS.bin" to false)
            lower == "st0010.bin" || lower == "st-0010.bin" -> listOf("ST0010.bin" to true, "snes/ST0010.bin" to false)
            lower == "cx4.bin" || lower == "cx4.rom" -> listOf("cx4.bin" to true, "snes/cx4.bin" to false)
            lower == "dsp1.bin" || lower == "dsp1b.bin" || lower == "dsp1.rom" -> listOf("dsp1.bin" to true, "dsp1b.bin" to false, "snes/dsp1.bin" to false)
            lower == "dsp2.bin" -> listOf("dsp2.bin" to true, "snes/dsp2.bin" to false)
            lower == "dsp3.bin" -> listOf("dsp3.bin" to true, "snes/dsp3.bin" to false)
            lower == "dsp4.bin" -> listOf("dsp4.bin" to true, "snes/dsp4.bin" to false)

            // PC Engine / TG16 / PC Engine CD
            lower == "syscard3.pce" || lower == "syscard30.pce" || lower == "syscard3.bin" -> listOf("syscard3.pce" to true, "pce/syscard3.pce" to false, "pcenginecd/syscard3.pce" to false)
            lower == "syscard2.pce" || lower == "syscard20.pce" -> listOf("syscard2.pce" to true, "pce/syscard2.pce" to false, "pcenginecd/syscard2.pce" to false)
            lower == "syscard1.pce" || lower == "syscard10.pce" -> listOf("syscard1.pce" to true, "pce/syscard1.pce" to false, "pcenginecd/syscard1.pce" to false)

            // Neo Geo Pocket
            lower == "npbios.bin" || lower == "ngp_bios.bin" -> listOf("npbios.bin" to true, "ngp/npbios.bin" to false)

            // WonderSwan
            lower == "wonder.bin" || lower == "ws_bios.bin" -> listOf("wonder.bin" to true, "wonderswan/wonder.bin" to false)

            // Atari 5200
            lower == "5200.rom" || lower == "5200.bin" || lower == "atari5200.rom" || lower == "atari_5200.rom" -> listOf("5200.rom" to true, "atari5200/5200.rom" to false)

            // Atari 7800
            lower == "7800.rom" || lower == "7800.bin" || lower == "7800 bios (u).rom" || lower == "atari7800.rom" || lower == "7800_bios.rom" -> listOf("7800.rom" to true, "7800 BIOS (U).rom" to false, "atari7800/7800.rom" to false)

            // Atari Lynx
            lower == "lynxboot.img" || lower == "lynxboot.bin" || lower == "lynx.rom" || lower == "lynx_boot.img" || lower == "lynx_boot.bin" -> listOf("lynxboot.img" to true, "lynx/lynxboot.img" to false)

            // PlayStation 1 (PS1)
            lower == "scph5501.bin" || lower == "scph7001.bin" || lower == "scph1001.bin" || lower == "psxonpsp660.bin" -> {
                listOf("scph5501.bin" to true, "scph1001.bin" to false, "scph7001.bin" to false, "psx/scph5501.bin" to false)
            }
            lower == "scph5502.bin" || lower == "scph7502.bin" || lower == "scph1002.bin" -> {
                listOf("scph5502.bin" to true, "scph7502.bin" to false, "scph1002.bin" to false, "psx/scph5502.bin" to false)
            }
            lower == "scph5500.bin" || lower == "scph1000.bin" || lower == "scph7000.bin" -> {
                listOf("scph5500.bin" to true, "scph1000.bin" to false, "scph7000.bin" to false, "psx/scph5500.bin" to false)
            }

            // Nintendo 64 64DD IPL
            lower == "64dd_ipl_us.bin" || lower == "64dd_ipl_jp.bin" || lower == "64dd_ipl_dev.bin" -> {
                listOf(lower to true, "n64/$lower" to false)
            }

            // Sega Saturn
            lower == "sega_101.bin" || lower == "saturn_bios.bin" -> listOf("sega_101.bin" to true, "saturn/sega_101.bin" to false)
            lower == "mpr-17933.bin" -> listOf("mpr-17933.bin" to true, "saturn/mpr-17933.bin" to false)

            // Arcade / Neo Geo / Neo Geo CD / Sega NAOMI / Sammy Atomiswave
            lower == "neogeo.zip" -> listOf("neogeo.zip" to true, "fbneo/neogeo.zip" to false, "neocd/neogeo.zip" to false)
            lower == "neocd.zip" || lower == "neocdz.zip" -> listOf("neocd.zip" to true, "neocdz.zip" to false, "neocd/neocd.zip" to false, "fbneo/neocd.zip" to false, "fbneo/neocdz.zip" to false)
            lower == "neocd.bin" || lower == "uni-bioscd.rom" || lower == "neocd_z.rom" || lower == "neocd_f.rom" || lower == "neocd_t.rom" || lower == "top-sp1.bin" || lower == "front-sp1.bin" || lower == "000-lo.lo" -> listOf(lower to true, "neocd/$lower" to false, "fbneo/$lower" to false)
            lower == "naomi.zip" || lower == "naomi2.zip" || lower == "awbios.zip" || lower == "hod2bios.zip" || lower == "f355bios.zip" || lower == "f355dlx.zip" || lower == "airlbios.zip" -> {
                listOf(lower to true, "dc/$lower" to true)
            }

            // Nintendo GameCube IPL BIOS (2 MB / 2,097,152 bytes) - Named by region
            fileSizeBytes == 2097152L && (lower.contains("ipl") || lower.contains("gamecube") || lower.contains("gc_")) &&
                (lower.contains("usa") || lower.contains("ntsc-u") || lower.contains("ntsc_u") || lower.contains("(u)") || lower.contains("[u]") || lower == "ipl_us.bin") -> {
                getGameCubeRegionTargets("USA")
            }
            fileSizeBytes == 2097152L && (lower.contains("ipl") || lower.contains("gamecube") || lower.contains("gc_")) &&
                (lower.contains("eur") || lower.contains("pal") || lower.contains("europe") || lower.contains("(e)") || lower.contains("[e]") || lower == "ipl_eu.bin") -> {
                getGameCubeRegionTargets("EUR")
            }
            fileSizeBytes == 2097152L && (lower.contains("ipl") || lower.contains("gamecube") || lower.contains("gc_")) &&
                (lower.contains("jap") || lower.contains("jpn") || lower.contains("japan") || lower.contains("ntsc-j") || lower.contains("ntsc_j") || lower.contains("(j)") || lower.contains("[j]") || lower == "ipl_jp.bin") -> {
                getGameCubeRegionTargets("JAP")
            }

            // Dolphin / Sega Triforce GameSettings .ini files (e.g. SBGG.ini, SBHA.ini, GNLE82.ini, GKPJ6E.ini)
            lower.endsWith(".ini") && fileSizeBytes in 10..512_000L -> {
                val cleanIniName = File(fileName).name
                listOf(
                    "GameSettings/$cleanIniName" to true,
                    "Triforce/$cleanIniName" to false,
                    "dolphin-emu/Sys/GameSettings/$cleanIniName" to false,
                    "dolphin-emu/Sys/Triforce/$cleanIniName" to false,
                    "dolphin-emu/User/GameSettings/$cleanIniName" to false,
                    "dolphin-emu/User/Triforce/$cleanIniName" to false
                )
            }

            // Unknown but user specifically selected a binary BIOS file (must be <= 16MB)
            fileSizeBytes in 1..16_777_216L && (lower.endsWith(".bin") || lower.endsWith(".rom") || lower.endsWith(".pce") || lower.endsWith(".sms") || lower.endsWith(".gg") || lower.endsWith(".gcm")) -> {
                listOf(fileName to true)
            }

            else -> emptyList()
        }
    }

    /**
     * Returns the full list of destination paths inside /system/ for a specific GameCube IPL region ("USA", "EUR", or "JAP").
     */
    fun getGameCubeRegionTargets(region: String): List<Pair<String, Boolean>> {
        val reg = region.uppercase().trim()
        val aliasName = when (reg) {
            "EUR", "PAL" -> "IPL_EUR.bin"
            "JAP", "JPN", "JP" -> "IPL_JAP.bin"
            else -> "IPL_USA.bin"
        }
        val cleanReg = when (reg) {
            "EUR", "PAL" -> "EUR"
            "JAP", "JPN", "JP" -> "JAP"
            else -> "USA"
        }
        return listOf(
            "GC/$cleanReg/IPL.bin" to true,
            aliasName to false,
            "dolphin-emu/Sys/GC/$cleanReg/IPL.bin" to false,
            "dolphin-emu/User/GC/$cleanReg/IPL.bin" to false
        )
    }

    /**
     * Detects the region ("USA", "EUR", or "JAP") of a 2MB GameCube IPL.bin file by inspecting:
     * 1. Filename / parent folder hints (USA, EUR, PAL, JAP, JPN)
     * 2. Plaintext ASCII header in the first 256 bytes ("PAL ", "MPAL", "NTSC")
     * 3. Known official Redump/Dolphin CRC32 hashes of all GameCube IPL revisions
     */
    fun detectGameCubeIplRegion(
        fileName: String,
        parentFolderHint: String? = null,
        headerBytes: ByteArray? = null,
        crc32Value: Long? = null
    ): String {
        val combinedHint = "${parentFolderHint ?: ""}/$fileName".lowercase()
        when {
            combinedHint.contains("eur") || combinedHint.contains("pal") || combinedHint.contains("europe") || combinedHint.contains("(e)") || combinedHint.contains("/e/") -> return "EUR"
            combinedHint.contains("jap") || combinedHint.contains("jpn") || combinedHint.contains("japan") || combinedHint.contains("ntsc-j") || combinedHint.contains("ntsc_j") || combinedHint.contains("(j)") || combinedHint.contains("/j/") -> return "JAP"
            combinedHint.contains("usa") || combinedHint.contains("ntsc-u") || combinedHint.contains("ntsc_u") || combinedHint.contains("(u)") || combinedHint.contains("/u/") -> return "USA"
        }

        // Known official CRC32 checksums for GameCube IPL ROMs:
        // EUR/PAL: 0x62809822 (PAL v1.0), 0x8372A1E2 (PAL v1.1), 0xD235E3F9 (PAL v1.2)
        // JAP/NTSC-J: 0x6DAC1F2A (NTSC-J v1.0), 0xD5E6FEE0 (NTSC-J v1.1), 0x87424396 (NTSC-J v1.2)
        // USA/NTSC-U: 0x6D740AE7 (NTSC-U v1.0), 0xD5E6FEE0 / 0x032A9E40 (NTSC-U v1.1), 0x8B7C2D05 (NTSC-U v1.2)
        if (crc32Value != null) {
            when (crc32Value and 0xFFFFFFFFL) {
                0x62809822L, 0x8372A1E2L, 0xD235E3F9L, 0x705283C3L -> return "EUR"
                0x6DAC1F2AL, 0x87424396L, 0x569A220CL -> return "JAP"
                0x6D740AE7L, 0x8B7C2D05L, 0x032A9E40L -> return "USA"
            }
        }

        if (headerBytes != null && headerBytes.isNotEmpty()) {
            val headStr = String(headerBytes, 0, minOf(headerBytes.size, 256), Charsets.US_ASCII)
            if (headStr.contains("PAL", ignoreCase = true)) {
                return "EUR"
            }
            if (headStr.contains("NTSC", ignoreCase = true)) {
                // Distinguish NTSC-J v1.0 ("NTSC Revision 1.0" with early 2001/05 date) vs NTSC-U
                if (headStr.contains("2001/05") || headStr.contains("JPN") || headStr.contains("JAP")) {
                    return "JAP"
                }
                return "USA"
            }
        }

        return "USA"
    }

    fun detectGameCubeIplRegionFromFile(file: File, parentHint: String? = null): String {
        if (!file.exists() || !file.isFile) return "USA"
        return try {
            val header = ByteArray(256)
            var headerRead = 0
            val crc = java.util.zip.CRC32()
            file.inputStream().buffered(32768).use { input ->
                val buf = ByteArray(32768)
                var len: Int
                while (input.read(buf).also { len = it } > 0) {
                    if (headerRead < 256) {
                        val toCopy = minOf(256 - headerRead, len)
                        System.arraycopy(buf, 0, header, headerRead, toCopy)
                        headerRead += toCopy
                    }
                    crc.update(buf, 0, len)
                }
            }
            detectGameCubeIplRegion(
                fileName = file.name,
                parentFolderHint = parentHint ?: file.parentFile?.name,
                headerBytes = header,
                crc32Value = crc.value
            )
        } catch (_: Exception) {
            detectGameCubeIplRegion(file.name, parentHint ?: file.parentFile?.name)
        }
    }

    private fun detectGameCubeIplRegionFromUri(context: Context, uri: Uri, rawName: String, parentHint: String? = null): String {
        return try {
            val header = ByteArray(256)
            var headerRead = 0
            val crc = java.util.zip.CRC32()
            context.contentResolver.openInputStream(uri)?.buffered(32768)?.use { input ->
                val buf = ByteArray(32768)
                var len: Int
                while (input.read(buf).also { len = it } > 0) {
                    if (headerRead < 256) {
                        val toCopy = minOf(256 - headerRead, len)
                        System.arraycopy(buf, 0, header, headerRead, toCopy)
                        headerRead += toCopy
                    }
                    crc.update(buf, 0, len)
                }
            }
            detectGameCubeIplRegion(
                fileName = rawName,
                parentFolderHint = parentHint ?: uri.path,
                headerBytes = header,
                crc32Value = crc.value
            )
        } catch (_: Exception) {
            detectGameCubeIplRegion(rawName, parentHint ?: uri.path)
        }
    }

    /**
     * Imports a list of user-selected individual BIOS file URIs.
     */
    fun importBiosFromUris(context: Context, uris: List<Uri>): SyncResult {
        val sysDir = getSystemDir(context)
        var copiedCount = 0
        val installedNames = mutableListOf<String>()

        for (uri in uris) {
            try {
                val doc = DocumentFile.fromSingleUri(context, uri)
                val length = doc?.length() ?: 0L
                if (length > 16_777_216L) {
                    Log.w(TAG, "Skipping imported file over 16MB: ${doc?.name}")
                    continue
                }
                val rawName = doc?.name ?: uri.lastPathSegment?.substringAfterLast('/') ?: "bios.bin"
                val uriParentHint = uri.path ?: ""

                // Special smart detection for 2MB GameCube IPL.bin so USA, EUR, and JAP never overwrite each other
                val isGcIplCandidate = isGameCubeIplCandidate(
                    fileName = rawName,
                    fileSizeBytes = length,
                    parentPathHint = uriParentHint,
                    isSingleFileImport = true
                )
                val targets = if (isGcIplCandidate) {
                    val detectedRegion = detectGameCubeIplRegionFromUri(context, uri, rawName, uriParentHint)
                    // If user imports multiple identically named IPL.bin files and detectedRegion is already occupied by the exact same CRC,
                    // or if header was ambiguous NTSC (JAP vs USA), place in the free NTSC slot if one is already taken by a different file.
                    var finalRegion = detectedRegion
                    if (detectedRegion == "USA" || detectedRegion == "JAP") {
                        val primaryFile = File(sysDir, "GC/$detectedRegion/IPL.bin")
                        val altRegion = if (detectedRegion == "USA") "JAP" else "USA"
                        val altFile = File(sysDir, "GC/$altRegion/IPL.bin")
                        if (primaryFile.exists() && primaryFile.length() == 2097152L && (!altFile.exists() || altFile.length() != 2097152L)) {
                            // Check if the incoming file is different from the existing primaryFile
                            val incomingCrc = try {
                                val crc = java.util.zip.CRC32()
                                context.contentResolver.openInputStream(uri)?.use { inp ->
                                    val b = ByteArray(16384)
                                    var r: Int
                                    while (inp.read(b).also { r = it } > 0) crc.update(b, 0, r)
                                }
                                crc.value
                            } catch (_: Exception) { -1L }
                            val existingCrc = try {
                                val crc = java.util.zip.CRC32()
                                primaryFile.inputStream().use { inp ->
                                    val b = ByteArray(16384)
                                    var r: Int
                                    while (inp.read(b).also { r = it } > 0) crc.update(b, 0, r)
                                }
                                crc.value
                            } catch (_: Exception) { -2L }
                            if (incomingCrc != -1L && incomingCrc != existingCrc) {
                                finalRegion = altRegion
                            }
                        }
                    }
                    getGameCubeRegionTargets(finalRegion)
                } else {
                    getBiosTargetSpecs(rawName, length, uriParentHint)
                }

                if (targets.isEmpty()) {
                    val dest = File(sysDir, rawName)
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        dest.outputStream().use { output ->
                            input.copyTo(output, bufferSize = 16384)
                        }
                    }
                    dest.setReadable(true, false)
                    copiedCount++
                    installedNames.add(rawName)
                } else {
                    for ((targetName, isPrimary) in targets) {
                        val dest = if (targetName.contains('/')) {
                            val subFile = File(sysDir, targetName)
                            subFile.parentFile?.mkdirs()
                            subFile
                        } else {
                            File(sysDir, targetName)
                        }
                        context.contentResolver.openInputStream(uri)?.use { input ->
                            dest.outputStream().use { output ->
                                input.copyTo(output, bufferSize = 16384)
                            }
                        }
                        dest.setReadable(true, false)
                        if (isPrimary) {
                            copiedCount++
                            installedNames.add(targetName)
                        }
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error importing BIOS URI $uri: ${e.message}", e)
            }
        }

        defaultBiosLinksEnsured = false
        ensureDefaultBiosLinks(context, force = true)
        return SyncResult(
            success = copiedCount > 0,
            copiedCount = copiedCount,
            message = if (copiedCount > 0) {
                "✓ $copiedCount archivo(s) BIOS importados: ${installedNames.take(4).joinToString(", ")}"
            } else {
                "No se pudieron importar los archivos seleccionados."
            }
        )
    }

    /**
     * Scans the user-selected SAF tree directory for all retro console BIOS files,
     * copies them physically into context.filesDir/system/ with readable permissions.
     */
    fun syncFromSafTree(context: Context, treeUri: Uri): SyncResult {
        return try {
            try {
                context.contentResolver.takePersistableUriPermission(
                    treeUri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (e: Exception) {
                Log.w(TAG, "Could not take persistable URI permission: ${e.message}")
            }

            val docDir = DocumentFile.fromTreeUri(context, treeUri)
                ?: return SyncResult(false, 0, "No se pudo acceder a la carpeta seleccionada")

            val sysDir = getSystemDir(context)
            var copiedCount = 0
            val installedNames = mutableListOf<String>()

            fun scanDir(dir: DocumentFile, parentPathHint: String = "") {
                val files = dir.listFiles()
                for (file in files) {
                    if (file.isDirectory) {
                        val nextHint = if (parentPathHint.isEmpty()) (file.name ?: "") else "$parentPathHint/${file.name ?: ""}"
                        scanDir(file, nextHint)
                        continue
                    }
                    val length = file.length()
                    // CRITICAL: Skip any file over 16MB (e.g. 400MB ROMs like Sonic R.chd) to avoid OOM
                    if (length > 16_777_216L || length <= 0L) {
                        continue
                    }
                    val name = file.name ?: continue
                    val isGcIplCandidate = isGameCubeIplCandidate(
                        fileName = name,
                        fileSizeBytes = length,
                        parentPathHint = parentPathHint,
                        isSingleFileImport = false
                    )
                    val targets = if (isGcIplCandidate) {
                        val detectedReg = detectGameCubeIplRegionFromUri(context, file.uri, name, parentPathHint)
                        getGameCubeRegionTargets(detectedReg)
                    } else {
                        getBiosTargetSpecs(name, length, parentPathHint)
                    }

                    if (targets.isNotEmpty()) {
                        try {
                            for ((targetName, isPrimary) in targets) {
                                val dest = if (targetName.contains('/')) {
                                    val subFile = File(sysDir, targetName)
                                    subFile.parentFile?.mkdirs()
                                    subFile
                                } else {
                                    File(sysDir, targetName)
                                }
                                val lowerTarget = dest.name.lowercase()
                                val isWritableNvram = lowerTarget == "firmware.bin" ||
                                    lowerTarget == "wfcsettings.bin" ||
                                    lowerTarget == "dc_flash.bin" ||
                                    lowerTarget == "dc_nvmem.bin" ||
                                    (lowerTarget.startsWith("vmu_save_") && lowerTarget.endsWith(".bin"))
                                if (isWritableNvram && dest.exists() && dest.length() >= 1024L) {
                                    dest.setReadable(true, false)
                                    dest.setWritable(true, false)
                                    if (isPrimary) {
                                        copiedCount++
                                        installedNames.add(targetName)
                                    }
                                    Log.i(TAG, "Preserved existing writable NVRAM/Firmware: ${dest.absolutePath} (${dest.length()} B)")
                                    continue
                                }
                                if (dest.exists() && dest.length() == length && !targetName.startsWith("GC/") && !targetName.startsWith("Triforce/")) {
                                    if (isPrimary) {
                                        copiedCount++
                                        installedNames.add(targetName)
                                    }
                                    continue
                                }
                                context.contentResolver.openInputStream(file.uri)?.use { input ->
                                    dest.outputStream().use { output ->
                                        input.copyTo(output, bufferSize = 16384)
                                    }
                                }
                                dest.setReadable(true, false)
                                dest.setWritable(true, false)
                                if (isPrimary) {
                                    copiedCount++
                                    installedNames.add(targetName)
                                }
                                Log.i(TAG, "Copied BIOS $name -> ${dest.absolutePath} (${dest.length()} B)")
                                TelemetryLogger.log("BIOS", "Copiada BIOS $name -> ${dest.name} (${dest.length()} B)")
                            }
                        } catch (e: Exception) {
                            Log.e(TAG, "Error copying BIOS file $name: ${e.message}", e)
                            TelemetryLogger.logError("BIOS", "Error copiando BIOS $name", e)
                        }
                    }
                }
            }

            scanDir(docDir)
            defaultBiosLinksEnsured = false
            ensureDefaultBiosLinks(context, force = true)

            val summaryMsg = if (copiedCount > 0) {
                "✓ ¡$copiedCount archivo(s) BIOS sincronizados correctamente en /system/! (${installedNames.distinct().take(5).joinToString(", ")})"
            } else {
                "Se escaneó la carpeta pero no se encontraron archivos BIOS reconocibles (.bin, .rom, .gcm, .sms, .gg, .pce, .zip)."
            }

            SyncResult(
                success = copiedCount > 0,
                copiedCount = copiedCount,
                message = summaryMsg
            )
        } catch (e: Exception) {
            Log.e(TAG, "Failed syncing BIOS: ${e.message}", e)
            TelemetryLogger.logError("BIOS", "Error sincronizando carpeta de BIOS", e)
            SyncResult(false, 0, "Error al sincronizar BIOS: ${e.message}")
        }
    }

    /**
     * Activates a specific BIOS file for a system by linking/mirroring it to standard search targets
     * (e.g. scph1001.bin and bios.bin for PSX, gba_bios.bin for GBA) in context.filesDir/system/.
     */
    fun activateSystemBios(context: Context, sysKey: String, biosFileName: String): Boolean {
        val sysDir = getSystemDir(context)
        val trimmed = biosFileName.trim()
        if (trimmed.isBlank() || trimmed.equals("auto", ignoreCase = true)) {
            return ensureDefaultBiosLinks(context)
        }

        val sourceFile = File(sysDir, trimmed).takeIf { it.exists() }
            ?: File(sysDir, trimmed.lowercase()).takeIf { it.exists() }
            ?: File(sysDir, trimmed.uppercase()).takeIf { it.exists() }
            ?: return false

        return try {
            val key = sysKey.lowercase().trim()
            if (key in listOf("psx", "ps1", "playstation", "sony_playstation")) {
                val targets = listOf("scph1001.bin", "scph7001.bin", "bios.bin")
                for (target in targets) {
                    val dest = File(sysDir, target)
                    if (dest.name.lowercase() != sourceFile.name.lowercase()) {
                        dest.writeBytes(sourceFile.readBytes())
                        dest.setReadable(true, false)
                    }
                }
            } else if (key == "gba") {
                val dest = File(sysDir, "gba_bios.bin")
                if (dest.name.lowercase() != sourceFile.name.lowercase()) {
                    dest.writeBytes(sourceFile.readBytes())
                    dest.setReadable(true, false)
                }
            } else if (key == "gb") {
                val dest = File(sysDir, "gb_bios.bin")
                if (dest.name.lowercase() != sourceFile.name.lowercase()) {
                    dest.writeBytes(sourceFile.readBytes())
                    dest.setReadable(true, false)
                }
            } else if (key == "gbc") {
                val dest = File(sysDir, "gbc_bios.bin")
                if (dest.name.lowercase() != sourceFile.name.lowercase()) {
                    dest.writeBytes(sourceFile.readBytes())
                    dest.setReadable(true, false)
                }
            }
            Log.i(TAG, "Activated BIOS: $biosFileName for system: $sysKey")
            TelemetryLogger.log("BIOS", "BIOS activada para $sysKey: $biosFileName")
            true
        } catch (e: Exception) {
            Log.e(TAG, "Error activating BIOS $biosFileName: ${e.message}", e)
            TelemetryLogger.logError("BIOS", "Error activando BIOS $biosFileName ($sysKey)", e)
            false
        }
    }

    /**
     * Ensures fallback standard BIOS links exist if valid alternate BIOS files are found
     * (e.g. if scph5501.bin is installed, ensure scph1001.bin and bios.bin exist for legacy cores).
     */
    fun ensureDefaultBiosLinks(context: Context, force: Boolean = false): Boolean {
        if (defaultBiosLinksEnsured && !force) return true
        val sysDir = getSystemDir(context)
        try {

            // 0. Sync any BIOS files placed inside subfolders (/system/nds/, /system/gba/, /system/psx/, etc.) up to /system/
            sysDir.listFiles()?.filter { it.isDirectory && it.name != "desactivar" }?.forEach { subDir ->
                subDir.listFiles()?.filter { it.isFile && !it.name.lowercase().endsWith(".binoff") && it.length() in 1..16_777_216L }?.forEach { subFile ->
                    val specs = getBiosTargetSpecs(subFile.name, subFile.length(), subDir.name)
                    for ((targetName, _) in specs) {
                        if (!targetName.contains('/')) {
                            val rootDest = File(sysDir, targetName)
                            if (!rootDest.exists()) {
                                try {
                                    subFile.copyTo(rootDest, overwrite = false)
                                    rootDest.setReadable(true, false)
                                } catch (_: Exception) {}
                            }
                        }
                    }
                }
            }

            // 1. PSX BIOS mirroring across all standard filenames (512 KB / 524288 bytes)
            val psxCandidate = listOf("scph5501.bin", "scph1001.bin", "scph5502.bin", "scph5500.bin", "scph7001.bin", "SCPH5501.BIN", "SCPH1001.BIN", "psxonpsp660.bin", "bios.bin")
                .map { File(sysDir, it) }
                .firstOrNull { it.exists() && it.length() == 524288L }

            if (psxCandidate != null) {
                val psxTargets = listOf("scph5501.bin", "scph1001.bin", "scph5502.bin", "scph5500.bin", "scph7001.bin", "bios.bin")
                val bytes = psxCandidate.readBytes()
                for (target in psxTargets) {
                    val dest = File(sysDir, target)
                    if (!dest.exists()) {
                        dest.writeBytes(bytes)
                        dest.setReadable(true, false)
                    }
                }
                Log.i(TAG, "Mirrored PSX BIOS from ${psxCandidate.name} across standard targets")
            }

            // 2. Game Boy DMG Boot ROM mirroring (256 bytes)
            val gbCandidate = listOf("gb_bios.bin", "dmg_boot.bin", "gb_boot.bin", "dmg.bin", "gb.bin")
                .map { File(sysDir, it) }
                .firstOrNull { it.exists() && (it.length() == 256L || it.length() == 512L) }

            if (gbCandidate != null) {
                val gbTargets = listOf("gb_bios.bin", "dmg_boot.bin", "gb_boot.bin", "dmg.bin", "gb.bin")
                val bytes = gbCandidate.readBytes()
                for (target in gbTargets) {
                    val dest = File(sysDir, target)
                    if (!dest.exists()) {
                        dest.writeBytes(bytes)
                        dest.setReadable(true, false)
                    }
                }
            }

            // 3. Game Boy Color Boot ROM mirroring (2048 or 2304 bytes)
            val gbcCandidate = listOf("gbc_bios.bin", "gbc_boot.bin", "gbc.bin", "cgb_boot.bin")
                .map { File(sysDir, it) }
                .firstOrNull { it.exists() && (it.length() == 2048L || it.length() == 2304L) }

            if (gbcCandidate != null) {
                val gbcTargets = listOf("gbc_bios.bin", "gbc_boot.bin", "gbc.bin", "cgb_boot.bin")
                val bytes = gbcCandidate.readBytes()
                for (target in gbcTargets) {
                    val dest = File(sysDir, target)
                    if (!dest.exists()) {
                        dest.writeBytes(bytes)
                        dest.setReadable(true, false)
                    }
                }
            }

            // 4. Game Boy Advance BIOS mirroring (16384 bytes / 16 KB)
            val gbaCandidate = listOf("gba_bios.bin", "gbabios.bin", "gba.bin", "BIOSGBA.ROM", "biosgba.rom")
                .map { File(sysDir, it) }
                .firstOrNull { it.exists() && it.length() == 16384L }

            if (gbaCandidate != null) {
                val gbaTargets = listOf("gba_bios.bin", "gbabios.bin", "gba.bin")
                val bytes = gbaCandidate.readBytes()
                for (target in gbaTargets) {
                    val dest = File(sysDir, target)
                    if (!dest.exists()) {
                        dest.writeBytes(bytes)
                        dest.setReadable(true, false)
                    }
                }
            }

            // 5. Sega Dreamcast BIOS mirroring (/system/dc_boot.bin <-> /system/dc/dc_boot.bin & dc/dc_bios.bin) for Flycast
            val dcSubDir = File(sysDir, "dc").apply { mkdirs() }
            // Check for boot ROM (dc_boot.bin, dc_bios.bin, or boot.bin)
            val bootCandidates = listOf("dc_boot.bin", "dc_bios.bin", "boot.bin", "DC_BOOT.BIN", "DC_BIOS.BIN", "BOOT.BIN")
            val foundBoot = bootCandidates.map { File(sysDir, it) }.firstOrNull { it.exists() && it.length() > 0 }
                ?: bootCandidates.map { File(dcSubDir, it) }.firstOrNull { it.exists() && it.length() > 0 }
            if (foundBoot != null) {
                val targetRoot = File(sysDir, "dc_boot.bin")
                val targetSubBoot = File(dcSubDir, "dc_boot.bin")
                val targetSubBios = File(dcSubDir, "dc_bios.bin")
                val bootBytes = foundBoot.readBytes()
                if (!targetRoot.exists() || targetRoot.length() == 0L) {
                    targetRoot.writeBytes(bootBytes)
                    targetRoot.setReadable(true, false)
                }
                if (!targetSubBoot.exists() || targetSubBoot.length() == 0L) {
                    targetSubBoot.writeBytes(bootBytes)
                    targetSubBoot.setReadable(true, false)
                }
                if (!targetSubBios.exists() || targetSubBios.length() == 0L) {
                    targetSubBios.writeBytes(bootBytes)
                    targetSubBios.setReadable(true, false)
                }
            }

            // Check for flash NVRAM (dc_flash.bin, dc_nvmem.bin, flash.bin, nvmem.bin)
            // Flycast upstream nvmem.cpp specifically searches for %nvmem.bin -> dc/dc_nvmem.bin
            val flashCandidates = listOf("dc_nvmem.bin", "dc_flash.bin", "flash.bin", "nvmem.bin", "DC_NVMEM.BIN", "DC_FLASH.BIN", "FLASH.BIN", "NVMEM.BIN")
            val foundFlash = flashCandidates.map { File(dcSubDir, it) }.firstOrNull { it.exists() && it.length() > 0 }
                ?: flashCandidates.map { File(sysDir, it) }.firstOrNull { it.exists() && it.length() > 0 }
            if (foundFlash != null) {
                val targetRootFlash = File(sysDir, "dc_flash.bin")
                val targetRootNvmem = File(sysDir, "dc_nvmem.bin")
                val targetSubFlash = File(dcSubDir, "dc_flash.bin")
                val targetSubNvmem = File(dcSubDir, "dc_nvmem.bin")
                val flashBytes = foundFlash.readBytes()
                if (!targetRootFlash.exists() || targetRootFlash.length() == 0L) {
                    targetRootFlash.writeBytes(flashBytes)
                    targetRootFlash.setReadable(true, false)
                }
                if (!targetRootNvmem.exists() || targetRootNvmem.length() == 0L) {
                    targetRootNvmem.writeBytes(flashBytes)
                    targetRootNvmem.setReadable(true, false)
                }
                if (!targetSubFlash.exists() || targetSubFlash.length() == 0L) {
                    targetSubFlash.writeBytes(flashBytes)
                    targetSubFlash.setReadable(true, false)
                }
                if (!targetSubNvmem.exists() || targetSubNvmem.length() == 0L) {
                    targetSubNvmem.writeBytes(flashBytes)
                    targetSubNvmem.setReadable(true, false)
                }
            }



            // Mirror Sega NAOMI and Sammy Atomiswave BIOS zips between /system/ and /system/dc/ for Flycast
            val flycastArcadeBiosFiles = listOf("naomi.zip", "naomi2.zip", "awbios.zip", "hod2bios.zip", "f355bios.zip", "f355dlx.zip", "airlbios.zip")
            val flycastDirs = listOf(sysDir, dcSubDir)
            for (bName in flycastArcadeBiosFiles) {
                val src = flycastDirs.map { File(it, bName) }.firstOrNull { it.exists() && it.length() > 0 }
                    ?: flycastDirs.map { File(it, bName.uppercase()) }.firstOrNull { it.exists() && it.length() > 0 }
                if (src != null) {
                    for (dir in flycastDirs) {
                        val dst = File(dir, bName)
                        if (!dst.exists() || dst.length() != src.length()) {
                            try {
                                src.copyTo(dst, overwrite = true)
                                dst.setReadable(true, false)
                            } catch (_: Exception) {}
                        }
                    }
                }
            }

            // 6. Sega CD / Mega CD BIOS mirroring (131072 bytes / 128 KB)
            var scdAnyCandidate = listOf("bios_CD_U.bin", "bios_cd_u.bin", "BIOS_CD_U.BIN", "us_scd1_9210.bin", "us_scd2_9306.bin", "us_scd2_9303.bin", "segacd_usa.bin",
                "bios_CD_E.bin", "bios_cd_e.bin", "BIOS_CD_E.BIN", "eu_mcd1_9210.bin", "eu_mcd2_9303.bin", "eu_mcd2_9306.bin", "megacd_eu.bin",
                "bios_CD_J.bin", "bios_cd_j.bin", "BIOS_CD_J.BIN", "jp_mcd1_9112.bin", "jp_mcd2_9212.bin", "megacd_jp.bin")
                .map { File(sysDir, it) }
                .firstOrNull { it.exists() && it.length() == 131072L }
                ?: sysDir.listFiles()?.firstOrNull { it.isFile && it.length() == 131072L }

            val scdUSACandidate = listOf("bios_CD_U.bin", "bios_cd_u.bin", "BIOS_CD_U.BIN", "us_scd1_9210.bin", "us_scd2_9306.bin", "us_scd2_9303.bin", "segacd_usa.bin")
                .map { File(sysDir, it) }
                .firstOrNull { it.exists() && it.length() == 131072L } ?: scdAnyCandidate

            if (scdUSACandidate != null) {
                val targets = listOf("bios_CD_U.bin", "bios_cd_u.bin", "us_scd1_9210.bin", "us_scd2_9306.bin", "segacd_usa.bin")
                val bytes = scdUSACandidate.readBytes()
                for (target in targets) {
                    val dest = File(sysDir, target)
                    if (!dest.exists()) {
                        dest.writeBytes(bytes)
                        dest.setReadable(true, false)
                    }
                }
            }

            val scdEUCandidate = listOf("bios_CD_E.bin", "bios_cd_e.bin", "BIOS_CD_E.BIN", "eu_mcd1_9210.bin", "eu_mcd2_9303.bin", "eu_mcd2_9306.bin", "megacd_eu.bin")
                .map { File(sysDir, it) }
                .firstOrNull { it.exists() && it.length() == 131072L } ?: scdAnyCandidate

            if (scdEUCandidate != null) {
                val targets = listOf("bios_CD_E.bin", "bios_cd_e.bin", "eu_mcd1_9210.bin", "eu_mcd2_9303.bin", "megacd_eu.bin")
                val bytes = scdEUCandidate.readBytes()
                for (target in targets) {
                    val dest = File(sysDir, target)
                    if (!dest.exists()) {
                        dest.writeBytes(bytes)
                        dest.setReadable(true, false)
                    }
                }
            }

            val scdJAPCandidate = listOf("bios_CD_J.bin", "bios_cd_j.bin", "BIOS_CD_J.BIN", "jp_mcd1_9112.bin", "jp_mcd2_9212.bin", "megacd_jp.bin")
                .map { File(sysDir, it) }
                .firstOrNull { it.exists() && it.length() == 131072L } ?: scdAnyCandidate

            if (scdJAPCandidate != null) {
                val targets = listOf("bios_CD_J.bin", "bios_cd_j.bin", "jp_mcd1_9112.bin", "jp_mcd2_9212.bin", "megacd_jp.bin")
                val bytes = scdJAPCandidate.readBytes()
                for (target in targets) {
                    val dest = File(sysDir, target)
                    if (!dest.exists()) {
                        dest.writeBytes(bytes)
                        dest.setReadable(true, false)
                    }
                }
            }

            // 7. Genesis Plus GX & PicoDrive core options for Sega CD internal BRAM
            try {
                val optContent = "genesis_plus_gx_bram = \"per bios\"\ngenesis_plus_gx_ram_cart = \"disabled\"\ngenesis_plus_gx_bios = \"auto\"\n"
                val cfgFile = File(sysDir, "retroarch-core-options.cfg")
                if (!cfgFile.exists()) {
                    cfgFile.writeText(optContent)
                } else {
                    val txt = cfgFile.readText()
                    if (!txt.contains("genesis_plus_gx_bram")) cfgFile.appendText("genesis_plus_gx_bram = \"per bios\"\n")
                    if (!txt.contains("genesis_plus_gx_ram_cart")) cfgFile.appendText("genesis_plus_gx_ram_cart = \"disabled\"\n")
                }
                val gOptFile = File(sysDir, "genesis_plus_gx.opt")
                if (!gOptFile.exists()) {
                    gOptFile.writeText(optContent)
                } else {
                    val txt = gOptFile.readText()
                    if (!txt.contains("genesis_plus_gx_bram")) gOptFile.appendText("genesis_plus_gx_bram = \"per bios\"\n")
                    if (!txt.contains("genesis_plus_gx_ram_cart")) gOptFile.appendText("genesis_plus_gx_ram_cart = \"disabled\"\n")
                    if (!txt.contains("genesis_plus_gx_bios")) gOptFile.appendText("genesis_plus_gx_bios = \"auto\"\n")
                }

                val pOptFile = File(sysDir, "picodrive.opt")
                val picoContent = "picodrive_ram_cart = \"disabled\"\npicodrive_bios = \"auto\"\n"
                if (!pOptFile.exists()) {
                    pOptFile.writeText(picoContent)
                } else {
                    val txt = pOptFile.readText()
                    if (!txt.contains("picodrive_ram_cart")) pOptFile.appendText("picodrive_ram_cart = \"disabled\"\n")
                    if (!txt.contains("picodrive_bios")) pOptFile.appendText("picodrive_bios = \"auto\"\n")
                }
            } catch (e: Exception) {
                Log.w(TAG, "Could not write Sega CD core options: ${e.message}")
            }

            // 8. Sega Saturn BIOS mirroring (accepts all standard sizes 256KB - 4MB)
            val saturnCandidate = listOf("saturn_bios.bin", "sega_101.bin", "mpr-17933.bin", "mpr-18811-mx.ic1", "mpr-19351-mx.ic1", "SATURN_BIOS.BIN", "SEGA_101.BIN", "MPR-17933.BIN")
                .map { File(sysDir, it) }
                .firstOrNull { it.exists() && it.length() in 262144L..4194304L }
                ?: sysDir.listFiles()?.firstOrNull { it.isFile && it.length() in 262144L..4194304L && (it.name.contains("saturn", ignoreCase = true) || it.name.contains("sega_101", ignoreCase = true) || it.name.contains("17933", ignoreCase = true)) }

            if (saturnCandidate != null) {
                val saturnTargets = listOf("saturn_bios.bin", "sega_101.bin", "mpr-17933.bin")
                val bytes = saturnCandidate.readBytes()
                for (target in saturnTargets) {
                    val dest = File(sysDir, target)
                    if (!dest.exists() || dest.length() != saturnCandidate.length()) {
                        dest.writeBytes(bytes)
                        dest.setReadable(true, false)
                    }
                }
                Log.i(TAG, "Mirrored Saturn BIOS from ${saturnCandidate.name} (${saturnCandidate.length()} bytes) across standard targets (saturn_bios.bin, sega_101.bin, mpr-17933.bin)")
            }

            // Mirror SNK Neo Geo & Neo Geo CD BIOS files across /system/, /system/neocd/, and /system/fbneo/
            val neocdDir = File(sysDir, "neocd").apply { mkdirs() }
            val fbneoDir = File(sysDir, "fbneo").apply { mkdirs() }
            val ngFiles = listOf("neogeo.zip", "neocd.zip", "neocdz.zip", "neocd.bin", "uni-bioscd.rom", "neocd_z.rom", "neocd_f.rom", "neocd_t.rom", "top-sp1.bin", "front-sp1.bin", "000-lo.lo")
            val ngDirs = listOf(sysDir, neocdDir, fbneoDir)
            for (fname in ngFiles) {
                val src = ngDirs.map { File(it, fname) }.firstOrNull { it.exists() && it.length() > 0 }
                if (src != null) {
                    for (dir in ngDirs) {
                        val dst = File(dir, fname)
                        if (!dst.exists() || dst.length() != src.length()) {
                            try {
                                src.copyTo(dst, overwrite = true)
                                dst.setReadable(true, false)
                            } catch (_: Exception) {}
                        }
                    }
                }
            }
            // Alias neocd.zip <-> neocdz.zip and unpack ROM/LO files inside neocd.zip and neogeo.zip into /system/neocd/ for NeoCD core
            val neocdZip = File(sysDir, "neocd.zip").takeIf { it.exists() && it.length() > 0 }
                ?: File(sysDir, "neocdz.zip").takeIf { it.exists() && it.length() > 0 }
            if (neocdZip != null) {
                for (dir in ngDirs) {
                    for (alias in listOf("neocd.zip", "neocdz.zip")) {
                        val dst = File(dir, alias)
                        if (!dst.exists() || dst.length() != neocdZip.length()) {
                            try {
                                neocdZip.copyTo(dst, overwrite = true)
                                dst.setReadable(true, false)
                            } catch (_: Exception) {}
                        }
                    }
                }
            }
            val zipsToUnpackForNeoCd = listOfNotNull(
                neocdZip,
                File(sysDir, "neogeo.zip").takeIf { it.exists() && it.length() > 0 }
            )
            for (zipFile in zipsToUnpackForNeoCd) {
                try {
                    java.util.zip.ZipInputStream(zipFile.inputStream().buffered()).use { zis ->
                        var entry = zis.nextEntry
                        while (entry != null) {
                            if (!entry.isDirectory) {
                                val eName = File(entry.name).name
                                val eLower = eName.lowercase()
                                if (eLower.endsWith(".rom") || eLower.endsWith(".bin") || eLower.endsWith(".lo") || eLower.contains("sp1") || eLower.contains("neocd") || eLower.contains("uni-bios")) {
                                    val outFile = File(neocdDir, eName)
                                    if (!outFile.exists() || outFile.length() == 0L) {
                                        outFile.outputStream().use { zis.copyTo(it) }
                                        outFile.setReadable(true, false)
                                    }
                                }
                            }
                            entry = zis.nextEntry
                        }
                    }
                } catch (_: Exception) {}
            }

            // 9. GameCube 3-Region IPL BIOS mirroring (USA, EUR, JAP - 2,097,152 bytes each)
            val gcGenericFiles = listOf("IPL.bin", "ipl.bin", "gc_ipl.bin", "GC_IPL.BIN")
                .map { File(sysDir, it) }
                .filter { it.exists() && it.length() == 2097152L }
            for (gf in gcGenericFiles) {
                val detectedReg = detectGameCubeIplRegionFromFile(gf)
                val regTarget = File(sysDir, "GC/$detectedReg/IPL.bin")
                if (!regTarget.exists() || regTarget.length() != 2097152L) {
                    try {
                        regTarget.parentFile?.mkdirs()
                        gf.copyTo(regTarget, overwrite = true)
                        regTarget.setReadable(true, false)
                    } catch (_: Exception) {}
                }
            }
            val gcRegionSourceAliases = mapOf(
                "USA" to listOf("GC/USA/IPL.bin", "IPL_USA.bin", "ipl_usa.bin", "gc-ntsc-u.bin", "dolphin-emu/Sys/GC/USA/IPL.bin", "dolphin-emu/User/GC/USA/IPL.bin"),
                "EUR" to listOf("GC/EUR/IPL.bin", "IPL_EUR.bin", "IPL_PAL.bin", "ipl_eur.bin", "ipl_pal.bin", "gc-pal.bin", "dolphin-emu/Sys/GC/EUR/IPL.bin", "dolphin-emu/User/GC/EUR/IPL.bin"),
                "JAP" to listOf("GC/JAP/IPL.bin", "IPL_JAP.bin", "IPL_JPN.bin", "ipl_jap.bin", "ipl_jpn.bin", "gc-ntsc-j.bin", "dolphin-emu/Sys/GC/JAP/IPL.bin", "dolphin-emu/User/GC/JAP/IPL.bin")
            )
            for ((reg, aliases) in gcRegionSourceAliases) {
                val src = aliases.map { File(sysDir, it) }.firstOrNull { it.exists() && it.length() == 2097152L }
                if (src != null) {
                    for ((targetPath, _) in getGameCubeRegionTargets(reg)) {
                        val dst = File(sysDir, targetPath)
                        if (!dst.exists() || dst.length() != 2097152L) {
                            try {
                                dst.parentFile?.mkdirs()
                                src.copyTo(dst, overwrite = true)
                                dst.setReadable(true, false)
                            } catch (_: Exception) {}
                        }
                    }
                }
            }

            // 10. Sega Triforce optional segaboot.gcm mirroring
            val triforceCandidates = listOf("Triforce/segaboot.gcm", "triforce/segaboot.gcm", "segaboot.gcm", "SEGABOOT.GCM", "dolphin-emu/Sys/Triforce/segaboot.gcm", "dolphin-emu/User/Triforce/segaboot.gcm")
                .map { File(sysDir, it) }
            val foundTriforceBoot = triforceCandidates.firstOrNull { it.exists() && it.length() > 0L }
            if (foundTriforceBoot != null) {
                for (targetPath in listOf("Triforce/segaboot.gcm", "segaboot.gcm", "dolphin-emu/Sys/Triforce/segaboot.gcm", "dolphin-emu/User/Triforce/segaboot.gcm")) {
                    val dst = File(sysDir, targetPath)
                    if (!dst.exists() || dst.length() != foundTriforceBoot.length()) {
                        try {
                            dst.parentFile?.mkdirs()
                            foundTriforceBoot.copyTo(dst, overwrite = true)
                            dst.setReadable(true, false)
                        } catch (_: Exception) {}
                    }
                }
                // Clean up any accidental misrouted copies of segaboot.gcm inside GC/ or dc/ from earlier syncs
                try {
                    val triLen = foundTriforceBoot.length()
                    val triHead = ByteArray(128)
                    val triRead = foundTriforceBoot.inputStream().use { it.read(triHead) }
                    if (triRead >= 64) {
                        val suspectPaths = listOf(
                            "GC/USA/IPL.bin", "GC/EUR/IPL.bin", "GC/JAP/IPL.bin",
                            "IPL_USA.bin", "IPL_EUR.bin", "IPL_JAP.bin",
                            "dolphin-emu/Sys/GC/USA/IPL.bin", "dolphin-emu/Sys/GC/EUR/IPL.bin", "dolphin-emu/Sys/GC/JAP/IPL.bin",
                            "dolphin-emu/User/GC/USA/IPL.bin", "dolphin-emu/User/GC/EUR/IPL.bin", "dolphin-emu/User/GC/JAP/IPL.bin",
                            "dc_boot.bin", "dc/dc_boot.bin", "dc/dc_bios.bin"
                        )
                        for (sp in suspectPaths) {
                            val sf = File(sysDir, sp)
                            if (sf.exists() && sf.isFile && sf.length() == triLen) {
                                val sHead = ByteArray(triRead)
                                val sRead = sf.inputStream().use { it.read(sHead) }
                                if (sRead == triRead && sHead.contentEquals(triHead.copyOf(triRead))) {
                                    sf.delete()
                                    Log.i(TAG, "Cleaned up misrouted segaboot.gcm duplicate at $sp")
                                }
                            }
                        }
                    }
                } catch (_: Exception) {}
            }

            // 11. Nintendo 3DS Citra sysdata mirroring (aes_keys.txt, seeddb.bin, boot9.bin, boot11.bin)
            val savesDir = getSavesDir(context)
            val extFilesBase = context.getExternalFilesDir(null)
            for (n3dsFile in listOf("aes_keys.txt", "seeddb.bin", "boot9.bin", "boot11.bin")) {
                val srcCandidates = buildList {
                    add(File(sysDir, n3dsFile))
                    add(File(sysDir, "Citra/sysdata/$n3dsFile"))
                    add(File(sysDir, "citra-emu/sysdata/$n3dsFile"))
                    add(File(sysDir, "sysdata/$n3dsFile"))
                    add(File(sysDir, "3ds/$n3dsFile"))
                    add(File(sysDir, "n3ds/$n3dsFile"))
                    if (extFilesBase != null) {
                        add(File(extFilesBase, "config/citra/sysdata/$n3dsFile"))
                        add(File(extFilesBase, "config/azahar/sysdata/$n3dsFile"))
                    }
                }
                val foundSrc = srcCandidates.firstOrNull { it.exists() && it.length() > 0L }
                if (foundSrc != null) {
                    val dstLocations = listOf(
                        File(sysDir, n3dsFile),
                        File(sysDir, "Citra/sysdata/$n3dsFile"),
                        File(sysDir, "citra-emu/sysdata/$n3dsFile"),
                        File(sysDir, "sysdata/$n3dsFile"),
                        File(sysDir, "3ds/$n3dsFile"),
                        File(savesDir, "Citra/sysdata/$n3dsFile"),
                        File(savesDir, "3ds/Citra/sysdata/$n3dsFile"),
                        File(savesDir, "n3ds/Citra/sysdata/$n3dsFile")
                    )
                    for (dst in dstLocations) {
                        if (!dst.exists() || dst.length() != foundSrc.length()) {
                            try {
                                dst.parentFile?.mkdirs()
                                foundSrc.copyTo(dst, overwrite = true)
                                dst.setReadable(true, false)
                            } catch (_: Exception) {}
                        }
                    }
                }
            }

            ensureTriforceBiosIntroExtracted(context)
            ensurePspBiosIntroExtracted(context)
            ensurePspAssetsExtracted(context)
            defaultBiosLinksEnsured = true
            return true
        } catch (e: Exception) {
            Log.e(TAG, "Error ensuring default BIOS links: ${e.message}", e)
            return false
        }
    }

    /**
     * Ensures the built-in PPSSPP system assets (assets/ppsspp_assets.zip) containing
     * PPSSPP/ppge_atlas.zim, flash0/font/ltn0..15.pgf, lang/es_ES.ini, and compat.ini
     * are extracted into context.filesDir/system/PPSSPP/ so Sony PSP games render native
     * save/load dialogs and PGF fonts out of the box without requiring external BIOS files.
     */
    fun ensurePspAssetsExtracted(context: Context): File? {
        return try {
            val sysDir = getSystemDir(context)
            val ppssppDir = File(sysDir, "PPSSPP").apply { mkdirs() }
            val ppgeFile = File(ppssppDir, "ppge_atlas.zim")
            val fontFile = File(ppssppDir, "flash0/font/ltn0.pgf")
            if (!ppgeFile.exists() || ppgeFile.length() < 10_000L || !fontFile.exists()) {
                context.assets.open("ppsspp_assets.zip").use { rawIn ->
                    java.util.zip.ZipInputStream(rawIn.buffered()).use { zis ->
                        var entry = zis.nextEntry
                        val buffer = ByteArray(16384)
                        while (entry != null) {
                            val name = entry.name
                            if (!entry.isDirectory && !name.contains("..")) {
                                val outFile = File(sysDir, name)
                                outFile.parentFile?.mkdirs()
                                outFile.outputStream().use { out ->
                                    var len: Int
                                    while (zis.read(buffer).also { len = it } > 0) {
                                        out.write(buffer, 0, len)
                                    }
                                }
                                outFile.setReadable(true, false)
                            }
                            zis.closeEntry()
                            entry = zis.nextEntry
                        }
                    }
                }
                Log.i(TAG, "Extracted bundled ppsspp_assets.zip into ${ppssppDir.absolutePath}")
            }
            if (ppgeFile.exists() && ppgeFile.length() > 10_000L) {
                val rootPpge = File(sysDir, "ppge_atlas.zim")
                if (!rootPpge.exists()) {
                    try {
                        ppgeFile.copyTo(rootPpge, overwrite = false)
                        rootPpge.setReadable(true, false)
                    } catch (_: Exception) {}
                }
                val assetsSubPpge = File(ppssppDir, "assets/ppge_atlas.zim")
                if (!assetsSubPpge.exists()) {
                    try {
                        assetsSubPpge.parentFile?.mkdirs()
                        ppgeFile.copyTo(assetsSubPpge, overwrite = false)
                        assetsSubPpge.setReadable(true, false)
                    } catch (_: Exception) {}
                }
                return ppgeFile
            }
            null
        } catch (e: Exception) {
            Log.w(TAG, "Could not extract ppsspp_assets.zip: ${e.message}")
            null
        }
    }

    /**
     * Ensures the built-in Sega Triforce BIOS boot intro video (assets/triforce_bios_intro.mp4)
     * is extracted into system/Triforce/triforce_bios_intro.mp4 and returns the active file.
     * Automatically upgrades any legacy low-resolution cached intro to the new 960x720 HD vector version.
     */
    fun ensureTriforceBiosIntroExtracted(context: Context): File? {
        return try {
            val sysDir = getSystemDir(context)
            val triDir = File(sysDir, "Triforce").apply { mkdirs() }
            val targetFile = File(triDir, "triforce_bios_intro.mp4")
            val hdMarker = File(triDir, ".triforce_intro_hd_v2")

            if (!hdMarker.exists()) {
                context.assets.open("triforce_bios_intro.mp4").use { input ->
                    targetFile.outputStream().use { output ->
                        input.copyTo(output)
                    }
                }
                targetFile.setReadable(true, false)
                // Also update any mirrors in sysDir or sysDir/triforce
                for (mirror in listOf(File(sysDir, "triforce_bios_intro.mp4"), File(sysDir, "triforce/triforce_bios_intro.mp4"))) {
                    if (mirror.exists() && mirror.absolutePath != targetFile.absolutePath) {
                        try { targetFile.copyTo(mirror, overwrite = true) } catch (_: Exception) {}
                    }
                }
                try { hdMarker.writeText("960x720_hd") } catch (_: Exception) {}
                return targetFile
            }

            val customCandidates = listOf(
                targetFile,
                File(sysDir, "triforce/triforce_bios_intro.mp4"),
                File(sysDir, "triforce_bios_intro.mp4"),
                File(triDir, "triforce_intro.mp4"),
                File(sysDir, "triforce/triforce_intro.mp4")
            )
            val existing = customCandidates.firstOrNull { it.exists() && it.length() > 10_000L }
            if (existing != null) {
                if (existing.absolutePath != targetFile.absolutePath) {
                    existing.copyTo(targetFile, overwrite = true)
                }
                return if (targetFile.exists()) targetFile else existing
            }
            context.assets.open("triforce_bios_intro.mp4").use { input ->
                targetFile.outputStream().use { output ->
                    input.copyTo(output)
                }
            }
            targetFile.setReadable(true, false)
            try { hdMarker.writeText("960x720_hd") } catch (_: Exception) {}
            targetFile
        } catch (e: Exception) {
            Log.w(TAG, "Could not extract triforce_bios_intro.mp4: ${e.message}")
            null
        }
    }

    /**
     * Extracts the bundled Sony PSP BIOS & UMD boot intro video (assets/psp_bios_intro.mp4)
     * into context.filesDir/system/PPSSPP/psp_bios_intro.mp4 (and system/psp/psp_bios_intro.mp4) so that
     * it appears in the PSP BIOS list and can be played on game launch (or skipped via Skip BIOS).
     */
    fun ensurePspBiosIntroExtracted(context: Context): File? {
        val sysDir = getSystemDir(context)
        val ppssppDir = File(sysDir, "PPSSPP").apply { mkdirs() }
        val pspSubDir = File(sysDir, "psp").apply { mkdirs() }
        val targetFile = File(ppssppDir, "psp_bios_intro.mp4")
        val mirrorFile = File(pspSubDir, "psp_bios_intro.mp4")
        val rootMirrorFile = File(sysDir, "psp_bios_intro.mp4")
        if (targetFile.exists() && targetFile.length() > 10000L) {
            if (!mirrorFile.exists() || mirrorFile.length() != targetFile.length()) {
                try { targetFile.copyTo(mirrorFile, overwrite = true) } catch (_: Exception) {}
            }
            if (!rootMirrorFile.exists() || rootMirrorFile.length() != targetFile.length()) {
                try { targetFile.copyTo(rootMirrorFile, overwrite = true) } catch (_: Exception) {}
            }
            return targetFile
        }
        return try {
            context.assets.open("psp_bios_intro.mp4").use { input ->
                targetFile.outputStream().use { output ->
                    input.copyTo(output)
                }
            }
            targetFile.setReadable(true, false)
            try { targetFile.copyTo(mirrorFile, overwrite = true) } catch (_: Exception) {}
            try { targetFile.copyTo(rootMirrorFile, overwrite = true) } catch (_: Exception) {}
            targetFile
        } catch (e: Exception) {
            Log.w(TAG, "Could not extract psp_bios_intro.mp4: ${e.message}")
            null
        }
    }

    /**
     * Restores any legacy .binoff / desactivar/ files left over by older versions back to their normal filenames
     * and ensures default BIOS links exist. Fast Boot is handled natively via Libretro core options.
     */
    fun applySkipBiosFileRename(context: Context, systemType: String, skip: Boolean): Boolean {
        val sysDir = getSystemDir(context)
        val desactivarDir = File(sysDir, "desactivar")
        try {
            if (desactivarDir.exists()) {
                desactivarDir.listFiles()?.forEach { f ->
                    if (f.isFile) {
                        val cleanName = f.name.removeSuffix(".binoff")
                        val destFile = File(sysDir, cleanName)
                        if (!destFile.exists()) {
                            f.renameTo(destFile)
                        } else {
                            f.delete()
                        }
                    }
                }
                desactivarDir.deleteRecursively()
            }

            fun restoreBinoffInDir(dir: File) {
                dir.listFiles()?.forEach { f ->
                    if (f.isDirectory) {
                        restoreBinoffInDir(f)
                    } else if (f.isFile && f.name.lowercase().endsWith(".binoff")) {
                        val origName = f.name.substring(0, f.name.length - 7)
                        val origFile = File(dir, origName)
                        if (!origFile.exists()) {
                            f.renameTo(origFile)
                        } else {
                            f.delete()
                        }
                    }
                }
            }
            restoreBinoffInDir(sysDir)

            ensureDefaultBiosLinks(context)
            return true
        } catch (e: Exception) {
            Log.e(TAG, "Error in applySkipBiosFileRename: ${e.message}", e)
            return false
        }
    }

    /**
     * Generates a comprehensive summary log of all BIOS files in context.filesDir/system/,
     * and logs it to TelemetryLogger.
     */
    fun logAllBiosStatus(context: Context): String {
        val sysDir = getSystemDir(context)
        val files = sysDir.listFiles()?.filter { it.isFile } ?: emptyList()

        if (files.isEmpty()) {
            val msg = "📂 [/system/]: No se encontraron archivos de BIOS en la carpeta interna."
            TelemetryLogger.log("BIOS", msg)
            return msg
        }

        val sb = StringBuilder()
        sb.appendLine("==================================================")
        sb.appendLine("📂 RESUMEN Y ESTADO DE ARCHIVOS BIOS EN /system/ (Total en disco: ${files.size}):")

        val systemsToCheck = listOf("NDS", "PSX", "GBA", "GB", "GBC", "NES", "SNES", "32X", "SEGACD", "PCE")
        for (sys in systemsToCheck) {
            val st = checkSystemBios(context, sys)
            if (st.files.isNotEmpty()) {
                val presentFiles = st.files.filter { it.isPresent }
                if (presentFiles.isNotEmpty()) {
                    sb.appendLine("🎮 Sistema $sys:")
                    presentFiles.forEach { f ->
                        sb.appendLine("   ✅ [ACTIVA]: ${f.currentPhysicalName} (${f.actualBytes} B)")
                    }
                }
            }
        }
        sb.appendLine("==================================================")

        val logOutput = sb.toString()
        // TelemetryLogger.log("BIOS_STATUS", logOutput)
        return logOutput
    }

    data class SyncResult(
        val success: Boolean,
        val copiedCount: Int,
        val message: String
    )
}
