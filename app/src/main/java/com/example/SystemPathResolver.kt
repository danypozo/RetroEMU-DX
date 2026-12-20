package com.example

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.documentfile.provider.DocumentFile
import java.io.File

/**
 * Gestor centralizado para calcular y resolver las rutas y URIs de almacenamiento
 * de cada sistema de emulación basándose en una única carpeta raíz de ROMs (romsRootPath),
 * compatible con nomenclaturas de EmulationStation / ES-DE / RetroBat.
 * 
 * REGLA ESTRICTA: NUNCA crea carpetas de sistema automáticamente. Solo verifica su existencia.
 */
object SystemPathResolver {

    private var romsRootPathUriStr: String? = null
    private var secondaryRomsRootPathUriStr: String? = null
    @Volatile
    private var cachedRootUriStr: String? = null
    @Volatile
    private var cachedRootScanned: Boolean = false
    @Volatile
    private var cachedSubfolderUris: Map<String, Uri> = emptyMap()
    @Volatile
    private var cachedSecondaryRootUriStr: String? = null
    @Volatile
    private var cachedSecondaryRootScanned: Boolean = false
    @Volatile
    private var cachedSecondarySubfolderUris: Map<String, Uri> = emptyMap()
    @Volatile
    private var cachedPhysRootKey: String? = "__UNINIT__"
    @Volatile
    private var cachedPhysRootFile: File? = null
    @Volatile
    private var cachedSecPhysRootKey: String? = "__UNINIT__"
    @Volatile
    private var cachedSecPhysRootFile: File? = null
    private val explicitCustomSystemUris = java.util.concurrent.ConcurrentHashMap<String, Uri>()

    val systemFolderAliases: Map<String, List<String>> = mapOf(
        "nes" to listOf("nes", "fc", "famicom", "nintendones", "nintendo"),
        "snes" to listOf("snes", "sfc", "snesna", "superfamicom", "super_nintendo", "supernintendo", "super nintendo"),
        "gb" to listOf("gb", "gameboy", "dmg", "game boy"),
        "gbc" to listOf("gbc", "gameboycolor", "gbcolor", "game boy color"),
        "gba" to listOf("gba", "gameboyadvance", "game_boy_advance", "gameboy_advance", "agb", "game boy advance"),
        "genesis" to listOf("megadrive", "genesis", "md", "sega_genesis", "segagenesis", "sega_megadrive", "segamegadrive", "megadrive2", "sega_md", "mega drive", "megadrivejp"),
        "megadrive_msu" to listOf(
            "megadrive_msu", "megadrive-msu", "megadrivemsu", "megadrive msu",
            "mega drive msu", "mega_drive_msu", "mega-drive-msu",
            "megadrive_msu_md", "megadrive-msu-md", "megadrive msu-md", "megadrive msu md", "megadrivemsumd",
            "mega drive msu-md", "mega_drive_msu_md", "mega-drive-msu-md", "mega drive msu md",
            "megadrive_msu1", "megadrive-msu1", "megadrivemsu1", "megadrive msu1", "megadrive msu-1", "megadrive-msu-1", "megadrive_msu_1",
            "mega drive msu1", "mega drive msu-1", "megadrive (msu)", "megadrive (msu-md)", "mega drive (msu)", "mega drive (msu-md)",
            "megadrive msu (cd audio)", "mega drive msu (cd audio)", "megadrive_msu_cd", "megadrive-msu-cd", "megadrive msu cd", "megadrivemsucd",
            "sega megadrive msu", "sega mega drive msu", "sega_megadrive_msu", "sega-megadrive-msu",
            "sega_mega_drive_msu", "sega-mega-drive-msu", "segamegadrivemsu",
            "sega - mega drive msu", "sega - megadrive msu", "sega - genesis msu",
            "sega_md_msu", "sega-md-msu", "segamdmsu", "sega md msu",
            "sega_genesis_msu", "sega-genesis-msu", "sega genesis msu", "segagenesismsu",
            "md_msu", "md-msu", "mdmsu", "md msu", "md_msu1", "md-msu1", "mdmsu1", "md msu1", "md msu-1",
            "md_msu_md", "md-msu-md", "md msu-md", "mdmsumd",
            "msu-md", "msumd", "msu_md", "msu md",
            "msu-megadrive", "msu_megadrive", "msu megadrive", "msumegadrive",
            "msu-genesis", "msu_genesis", "msu genesis", "msugenesis",
            "genesis_msu", "genesis-msu", "genesis msu", "genesismsu",
            "genesis_msu_md", "genesis-msu-md", "genesis msu-md", "genesismsumd",
            "genesis_msu1", "genesis-msu1", "genesis msu1", "genesis msu-1",
            "gen_msu", "gen-msu", "gen msu", "genmsu", "smd_msu", "smd-msu", "smd msu", "smdmsu",
            "mdplus", "md+", "md-plus", "md_plus", "md plus",
            "megadrive+", "megadriveplus", "megadrive-plus", "megadrive_plus", "megadrive plus",
            "mega drive+", "mega drive plus", "genesis+", "genesisplus", "genesis-plus", "genesis_plus", "genesis plus"
        ),
        "segacd" to listOf("segacd", "sega_cd", "megacd", "mega_cd", "sega-cd", "mega-cd", "scd", "mcd", "sega cd", "mega cd"),
        "sms" to listOf("mastersystem", "sms", "sega_master_system", "segamastersystem", "sega_sms", "master system"),
        "sg1000" to listOf("sg1000", "sg-1000", "sega_sg1000", "segasg1000", "sega-sg1000", "sega_sg-1000", "sg_1000", "sega sg-1000", "sc3000", "sc-3000", "sg 1000"),
        "gamegear" to listOf("gamegear", "gg", "sega_game_gear", "segagamegear", "segagg", "game gear"),
        "sega32x" to listOf("sega32x", "32x", "sega_32x", "sega 32x", "mega32x"),
        "pce" to listOf("pcengine", "pce", "tg16", "turbografx", "turbografx16", "turbo_grafx_16", "turbografx-16", "pc engine"),
        "pcenginecd" to listOf(
            "pcenginecd", "pcecd", "pce-cd", "pce_cd", "pce cd",
            "pcengine-cd", "pcengine_cd", "pcengine cd", "pc engine cd", "pc_engine_cd", "pc-engine-cd", "pc-engine cd", "pc-engine_cd",
            "pce-cdrom", "pce_cdrom", "pcecdrom", "pce cdrom", "pce cd-rom", "pce-cd-rom", "pce_cd_rom",
            "pcengine-cdrom", "pcengine_cdrom", "pcenginecdrom", "pcengine cdrom", "pc engine cdrom", "pc engine cd-rom", "pc-engine-cdrom", "pc-engine cd-rom",
            "pce-cdrom2", "pce_cdrom2", "pcecdrom2", "pce cdrom2", "pcengine-cdrom2", "pcenginecdrom2", "pc engine cd-rom2",
            "cdrom2", "cd-rom2", "cd_rom2", "cd rom2", "supercd", "super cd", "super-cd", "super_cd", "supercdrom2", "super cd-rom2", "pce supercd", "pce-supercd",
            "tg-cd", "tgcd", "tg_cd", "tg cd", "tg16cd", "tg16-cd", "tg16_cd", "tg16 cd", "tg-16-cd", "tg-16 cd", "tg_16_cd", "tg-cdrom", "tgcdrom",
            "turbografxcd", "turbografx-cd", "turbografx_cd", "turbografx cd",
            "turbografx16cd", "turbografx16-cd", "turbografx16_cd", "turbografx16 cd",
            "turbografx-16-cd", "turbografx-16 cd", "turbografx_16_cd", "turbografx 16 cd",
            "turbo_grafx_cd", "turbo-grafx-cd", "turbo grafx cd", "turbografx-cdrom", "turbografx cd-rom",
            "nec pc engine cd", "nec_pc_engine_cd", "nec-pc-engine-cd", "nec - pc engine cd",
            "nec pcenginecd", "nec_pcenginecd", "nec-pcenginecd", "nec pcengine cd",
            "nec pcecd", "nec_pcecd", "nec-pcecd", "nec pce cd",
            "nec turbografx cd", "nec_turbografx_cd", "nec-turbografx-cd", "nec - turbografx-cd", "nec - turbografx cd",
            "turbocd", "turbo-cd", "turbo cd", "turbo_cd",
            "turboduo", "turbo-duo", "turbo_duo", "turbo duo", "pcengineduo", "pcengine-duo", "pceduo", "pce-duo", "duorx", "duo-rx",
            "supercdrom", "super cd-rom", "super-cd-rom", "pccd", "pc-cd", "pc cd", "pc_cd",
            "pc engine (cd)", "pce (cd)", "pcengine (cd)", "turbografx (cd)", "pc engine cd / turbografx-cd"
        ),
        "supergrafx" to listOf("supergrafx", "sgx", "pce_supergrafx", "super grafx"),
        "ngp" to listOf("ngp", "neogeopocket", "neo_geo_pocket", "neo geo pocket"),
        "ngpc" to listOf("ngpc", "neogeopocketcolor", "neo_geo_pocket_color", "ngpc_color", "neo geo pocket color"),
        "wonderswan" to listOf("wonderswan", "ws", "wswan", "wonder swan"),
        "wonderswancolor" to listOf("wonderswancolor", "wsc", "wswanc", "wswan_color", "wonderswan color", "wonder swan color"),
        "snes_msu1" to listOf("snesmsu", "snes msu", "snes-msu", "snes_msu1", "snes_msu", "snes-msu1", "snesmsu1", "msu1", "msu", "msu-1", "snes msu-1", "snes msu1", "snes msu 1"),
        "satellaview" to listOf(
            "satellaview", "bsx", "bs-x", "bs_x", "bs x",
            "nintendo_satellaview", "nintendo-satellaview", "nintendo satellaview", "nintendo - satellaview",
            "snes_satellaview", "snes-satellaview", "snes satellaview", "sfc_satellaview", "sfc-satellaview",
            "satellaview_bsx", "satellaview-bsx", "satellaview bsx", "snes_bsx", "snes-bsx", "snes bsx", "nintendo bs-x"
        ),
        "sufami" to listOf(
            "sufami", "sufamiturbo", "sufami_turbo", "sufami-turbo", "sufami turbo",
            "bandai_sufami_turbo", "bandai-sufami-turbo", "bandai sufami turbo", "bandai - sufami turbo",
            "nintendo_sufami_turbo", "nintendo-sufami-turbo", "nintendo sufami turbo", "nintendo - sufami turbo",
            "snes_sufami", "snes-sufami", "snes sufami"
        ),
        "atari2600" to listOf("atari2600", "a2600", "atari_2600", "atari-2600", "atari26", "2600", "atari"),
        "atari5200" to listOf("atari5200", "a5200", "atari_5200", "atari-5200", "atari52", "5200"),
        "atari7800" to listOf("atari7800", "a7800", "atari_7800", "atari-7800", "atari78", "7800"),
        "lynx" to listOf("lynx", "atarilynx", "atari_lynx", "atari-lynx"),
        "cps1" to listOf("cps1", "cps-1", "capcom1", "capcom-1"),
        "cps2" to listOf("cps2", "cps-2", "capcom2", "capcom-2"),
        "cps3" to listOf("cps3", "cps-3", "capcom3", "capcom-3"),
        "n64" to listOf("n64", "nintendo64", "nintendo_64", "nintendo-64", "z64", "v64"),
        "psx" to listOf("psx", "ps1", "playstation", "ps", "sony_playstation", "sonyplaystation", "psxroms", "psone"),
        "dreamcast" to listOf("dreamcast", "dc", "sega_dreamcast", "segadreamcast", "sega-dreamcast", "sega dreamcast"),
        "saturn" to listOf("saturn", "ss", "sega_saturn", "segasaturn", "sega-saturn", "sega saturn", "sega_ss", "segass", "saturno"),
        "nds" to listOf("nds", "ds", "nintendods", "nintendo_ds", "nintendo-ds", "ndsroms"),
        "n3ds" to listOf("3ds", "n3ds", "nintendo3ds", "nintendo_3ds", "nintendo-3ds", "nintendo 3ds", "3dsroms"),
        "3ds" to listOf("3ds", "n3ds", "nintendo3ds", "nintendo_3ds", "nintendo-3ds", "nintendo 3ds", "3dsroms"),
        "psp" to listOf("psp", "sonypsp", "sony_psp", "sony-psp", "sony psp", "playstationportable", "playstation_portable", "playstation-portable", "playstation portable", "psproms"),
        "neogeo" to listOf("neogeo", "neo_geo", "neo-geo", "neo geo", "ng", "neogeoaes", "neogeomvs", "aes", "mvs", "snk_neogeo", "snk-neogeo", "snkneogeo", "snk neo geo", "snk - neo geo"),
        "neogeocd" to listOf("neogeocd", "neocd", "neo_geo_cd", "neo-geo-cd", "neogeo_cd", "neogeo-cd", "neogeo cd", "neo geo cd", "ngcd", "neocdz", "neogeocdz", "snk_neogeocd", "snk-neogeocd", "snkneogeocd", "snk neo geo cd", "snk - neo geo cd"),
        "naomi2" to listOf("naomi2", "seganaomi2", "sega_naomi2", "sega-naomi2", "sega_naomi_2", "sega-naomi-2", "sega naomi 2", "naomi 2", "naomi_2", "naomi-2"),
        "naomi" to listOf("naomi", "seganaomi", "sega_naomi", "sega-naomi", "sega naomi", "naomi1", "naomigd", "naomi_gd"),
        "atomiswave" to listOf("atomiswave", "awave", "sammy_atomiswave", "sammy-atomiswave", "sammy atomiswave", "sammyatomiswave"),
        "triforce" to listOf("triforce", "sega_triforce", "sega-triforce", "sega triforce", "seganamcotriforce", "namco_triforce", "gc_triforce"),
        "gchd" to listOf("gchd", "gc_hd", "gc-hd", "gamecubehd", "gamecube_hd", "gamecube-hd", "gamecube hd", "nintendo gamecube hd", "nintendo_gamecube_hd"),
        "gc" to listOf("gc", "gamecube", "nintendo_gamecube", "nintendo-gamecube", "nintendogamecube", "nintendo gamecube"),
        "wii" to listOf("wii", "nintendo_wii", "nintendo-wii", "nintendowii", "nintendo wii")
    )

    /**
     * Devuelve todas las variantes de nombres de carpeta posibles para un sistema dado.
     */
    fun isArcadeSystem(sysTag: String?): Boolean {
        val tag = sysTag?.lowercase()?.trim() ?: return false
        return tag in listOf("cps1", "cps2", "cps3", "arcade", "mame", "fba", "fbneo", "neogeo", "naomi", "naomi2", "atomiswave", "triforce", "sega_triforce") ||
            tag.startsWith("cps") || tag.contains("arcade") || tag.contains("mame") || tag.contains("triforce")
    }

    private val compactStripRegex = Regex("""[\s_\-/().,]+""")

    private fun compactFolderKey(raw: String): String {
        return raw.lowercase().trim().replace(compactStripRegex, "")
    }

    fun isMdMsuIdentifier(rawLowerInput: String): Boolean {
        val rawLower = rawLowerInput.lowercase().trim()
        if (rawLower.isBlank()) return false
        if (rawLower.contains("snes") || rawLower.contains("super nintendo") || rawLower.contains("superfamicom") || Regex("""(^|[\s_\-/])sfc($|[\s_\-/])""").containsMatchIn(rawLower)) {
            return false
        }
        val compact = compactFolderKey(rawLower)
        if (compact in setOf(
                "megadrivemsu", "megadrivemsumd", "megadrivemsu1", "megadrivemsucd", "megadrivecdmsu",
                "segamegadrivemsu", "segamegadrivemsumd", "segamdmsu", "segagenesismsu", "segamsu", "segamsumd",
                "mdmsu", "mdmsumd", "mdmsu1", "msumd", "msu1md", "msumd1", "msumegadrive", "msugenesis",
                "genesismsu", "genesismsumd", "genesismsu1", "genmsu", "smdmsu",
                "mdplus", "md+", "megadriveplus", "megadrive+", "genesisplus", "genesis+"
            )
        ) {
            return true
        }
        if (rawLower.contains("msu") && (
                rawLower.contains("megadrive") || rawLower.contains("mega drive") ||
                rawLower.contains("mega_drive") || rawLower.contains("mega-drive") ||
                rawLower.contains("genesis") || rawLower.contains("sega") ||
                rawLower.contains("msumd") || rawLower.contains("msu-md") || rawLower.contains("msu_md") ||
                rawLower.contains("mdmsu") || rawLower.contains("md-msu") || rawLower.contains("md_msu") ||
                Regex("""(^|[\s_\-/(\[])(md|gen|smd)($|[\s_\-/)\]])""").containsMatchIn(rawLower)
            )
        ) {
            return true
        }
        if ((rawLower.contains("megadrive") || rawLower.contains("mega drive") || rawLower.contains("genesis")) &&
            (rawLower.contains("cd audio") || rawLower.contains("cdaudio") || rawLower.contains("audio cd"))
        ) {
            return true
        }
        return false
    }

    fun isPceCdIdentifier(rawLowerInput: String): Boolean {
        val rawLower = rawLowerInput.lowercase().trim()
        if (rawLower.isBlank()) return false
        val compact = compactFolderKey(rawLower)
        if (compact in setOf(
                "pcenginecd", "pcecd", "pccd", "pcenginecdrom", "pcecdrom", "pcenginecdrom2", "pcecdrom2",
                "cdrom2", "supercd", "supercdrom", "supercdrom2", "pcesupercd",
                "tgcd", "tg16cd", "tgcdrom", "tg16cdrom",
                "turbografxcd", "turbografx16cd", "turbografxcdrom", "turbografx16cdrom", "turbocd",
                "turboduo", "pcengineduo", "pceduo", "duorx",
                "necpcenginecd", "necpcecd", "necturbografxcd", "necturbografx16cd", "pcenginecdturbografxcd"
            )
        ) {
            return true
        }
        val hasPceToken = rawLower.contains("pcengine") || rawLower.contains("pc engine") ||
            rawLower.contains("pc-engine") || rawLower.contains("pc_engine") ||
            rawLower.contains("turbografx") || rawLower.contains("turbo grafx") ||
            rawLower.contains("turbo-grafx") || rawLower.contains("turbo_grafx") ||
            rawLower.contains("tg16") || rawLower.contains("tg-16") || rawLower.contains("tg_16") ||
            rawLower.contains("pce") || Regex("""(^|[\s_\-/(\[])tg($|[\s_\-/)\]])""").containsMatchIn(rawLower)
        val hasCdToken = rawLower.contains("cdrom") || rawLower.contains("cd-rom") || rawLower.contains("cd_rom") ||
            rawLower.contains("supercd") || compact.endsWith("cd") ||
            Regex("""(^|[\s_\-/(\[])cd($|[\s_\-/)\]])""").containsMatchIn(rawLower)
        return hasPceToken && hasCdToken
    }

    fun isSatellaviewIdentifier(rawLowerInput: String): Boolean {
        val rawLower = rawLowerInput.lowercase().trim()
        if (rawLower.isBlank()) return false
        val compact = compactFolderKey(rawLower)
        return rawLower.contains("satellaview") ||
            compact in setOf("bsx", "snesbsx", "sfcbsx", "nintendobsx", "superfamicombsx") ||
            Regex("""(^|[\s_\-/(\[])bs[-_ ]?x($|[\s_\-/)\]])""").containsMatchIn(rawLower)
    }

    fun isSufamiIdentifier(rawLowerInput: String): Boolean {
        val rawLower = rawLowerInput.lowercase().trim()
        if (rawLower.isBlank()) return false
        return rawLower.contains("sufami")
    }

    fun isSnesMsu1Identifier(rawLowerInput: String): Boolean {
        val rawLower = rawLowerInput.lowercase().trim()
        if (rawLower.isBlank() || isMdMsuIdentifier(rawLower)) return false
        val compact = compactFolderKey(rawLower)
        if (compact in setOf("snesmsu", "snesmsu1", "msu", "msu1", "sfcmsu", "sfcmsu1", "supernintendomsu", "supernintendomsu1")) {
            return true
        }
        return rawLower.contains("msu") && (
            rawLower.contains("snes") || rawLower.contains("super nintendo") || rawLower.contains("superfamicom") ||
                Regex("""(^|[\s_\-/(\[])sfc($|[\s_\-/)\]])""").containsMatchIn(rawLower)
        )
    }

    /**
     * Comprueba si el nombre de una carpeta de ROMs corresponde a un sistema dado,
     * combinando coincidencia exacta, compacta (sin espacios/guiones) y reglas flexibles
     * con protección cruzada estricta entre sistemas hermanos (Mega Drive vs MD MSU,
     * PC Engine vs PCE CD, SNES vs MSU-1/Satellaview/Sufami, Neo Geo vs Neo Geo CD, etc.).
     */
    fun matchesSystemFolderName(folderName: String, systemId: String): Boolean {
        val nameLower = folderName.lowercase().trim()
        if (nameLower.isBlank()) return false
        val canonicalId = normalizeSystemId(systemId)

        // Disambiguadores estrictos con prioridad absoluta
        if (isMdMsuIdentifier(nameLower)) return canonicalId == "megadrive_msu"
        if (isPceCdIdentifier(nameLower)) return canonicalId == "pcenginecd"
        if (isSatellaviewIdentifier(nameLower)) return canonicalId == "satellaview"
        if (isSufamiIdentifier(nameLower)) return canonicalId == "sufami"
        if (isSnesMsu1Identifier(nameLower)) return canonicalId == "snes_msu1"

        val aliases = getAliasesForSystem(canonicalId)
        if (aliases.any { it.equals(nameLower, ignoreCase = true) }) {
            return true
        }

        val nameCompact = compactFolderKey(nameLower)
        if (nameCompact.length >= 4) {
            val matchedCompact = aliases.any { alias ->
                val aliasCompact = compactFolderKey(alias)
                aliasCompact.length >= 4 && aliasCompact == nameCompact
            }
            if (matchedCompact) {
                // Protección cruzada adicional para sistemas hermanos
                if (canonicalId == "neogeo" && (nameCompact.contains("cd"))) return false
                if (canonicalId == "gc" && nameCompact.contains("hd")) return false
                if (canonicalId == "naomi" && nameCompact.contains("2")) return false
                return true
            }
        }
        return false
    }

    private fun isNestedSubfolderNameForSystem(childFolderName: String, childSystemId: String): Boolean {
        val lower = childFolderName.lowercase().trim()
        if (lower.isBlank()) return false
        val canonical = normalizeSystemId(childSystemId)
        if (matchesSystemFolderName(lower, canonical)) return true
        return when (canonical) {
            "megadrive_msu" -> lower in setOf("msu", "msu-md", "msu_md", "msumd", "msu md", "msu1", "msu-1", "md+", "mdplus", "md plus", "cd audio")
            "pcenginecd" -> lower in setOf("cd", "cdrom", "cd-rom", "cd_rom", "cdrom2", "cd-rom2", "cd_rom2", "cd rom2", "supercd", "super cd", "super-cd", "super_cd", "supercdrom2")
            else -> false
        }
    }

    private fun findNestedPhysicalSubdir(rootDir: File, childSystemId: String): File? {
        val parentSysId = when (normalizeSystemId(childSystemId)) {
            "megadrive_msu" -> "genesis"
            "pcenginecd" -> "pce"
            else -> return null
        }
        val parentDir = rootDir.listFiles()?.firstOrNull { it.isDirectory && matchesSystemFolderName(it.name, parentSysId) }
            ?: return null
        return parentDir.listFiles()?.firstOrNull { child ->
            child.isDirectory && child.exists() && isNestedSubfolderNameForSystem(child.name, childSystemId)
        }
    }

    private fun findNestedSafSubdir(context: Context, parentUri: Uri, childSystemId: String): Uri? {
        return try {
            val children = SafFastHelper.listChildren(context, parentUri)
            children.firstOrNull { child ->
                child.isDirectory && isNestedSubfolderNameForSystem(child.name, childSystemId)
            }?.uri
        } catch (_: Exception) {
            null
        }
    }

    fun getAliasesForSystem(systemId: String): List<String> {
        val lower = systemId.lowercase().trim()
        val direct = systemFolderAliases[lower]
        if (direct != null) return direct
        val normalized = normalizeSystemId(lower)
        systemFolderAliases[normalized]?.let { return it }
        for ((_, aliases) in systemFolderAliases) {
            if (aliases.any { it.equals(lower, ignoreCase = true) }) {
                return aliases
            }
        }
        return listOf(lower)
    }

    /**
     * Inicializa o actualiza la ruta raíz configurada.
     */
    fun setRomsRootPath(uriStr: String?) {
        if (romsRootPathUriStr != uriStr) {
            romsRootPathUriStr = uriStr
            cachedRootUriStr = null
            cachedRootScanned = false
            cachedSubfolderUris = emptyMap()
            cachedPhysRootKey = "__UNINIT__"
            cachedPhysRootFile = null
        }
    }

    fun setSecondaryRomsRootPath(uriStr: String?) {
        val clean = uriStr?.takeIf { it.isNotBlank() }
        if (secondaryRomsRootPathUriStr != clean) {
            secondaryRomsRootPathUriStr = clean
            cachedSecondaryRootUriStr = null
            cachedSecondaryRootScanned = false
            cachedSecondarySubfolderUris = emptyMap()
            cachedSecPhysRootKey = "__UNINIT__"
            cachedSecPhysRootFile = null
        }
    }

    /**
     * Invalida la caché de subcarpetas SAF de las carpetas raíz.
     */
    fun invalidateSubfolderCache() {
        cachedRootUriStr = null
        cachedRootScanned = false
        cachedSubfolderUris = emptyMap()
        cachedSecondaryRootUriStr = null
        cachedSecondaryRootScanned = false
        cachedSecondarySubfolderUris = emptyMap()
        cachedPhysRootKey = "__UNINIT__"
        cachedPhysRootFile = null
        cachedSecPhysRootKey = "__UNINIT__"
        cachedSecPhysRootFile = null
    }

    fun setExplicitCustomSystemUris(map: Map<String, String>) {
        explicitCustomSystemUris.clear()
        map.forEach { (k, v) ->
            if (v.isNotBlank()) {
                try {
                    explicitCustomSystemUris[normalizeSystemId(k)] = Uri.parse(v)
                } catch (_: Exception) {}
            }
        }
        invalidateSubfolderCache()
    }

    fun setExplicitCustomSystemUri(systemId: String, uri: Uri?) {
        val canonicalId = normalizeSystemId(systemId)
        if (uri != null) {
            explicitCustomSystemUris[canonicalId] = uri
        } else {
            explicitCustomSystemUris.remove(canonicalId)
        }
        invalidateSubfolderCache()
    }

    fun setExplicitCustomSystemUri(systemId: String, uriStr: String) {
        val parsed = uriStr.takeIf { it.isNotBlank() }?.let {
            try { Uri.parse(it) } catch (_: Exception) { null }
        }
        setExplicitCustomSystemUri(systemId, parsed)
    }

    fun hasExplicitCustomFolder(systemId: String): Boolean {
        return explicitCustomSystemUris.containsKey(normalizeSystemId(systemId))
    }

    fun getExplicitCustomSystemUri(systemId: String): Uri? {
        return explicitCustomSystemUris[normalizeSystemId(systemId)]
    }

    fun formatUriForDisplay(uri: Uri?): String {
        if (uri == null) return "Sin definir"
        val raw = try {
            Uri.decode(Uri.decode(uri.toString()))
        } catch (_: Exception) {
            uri.toString()
        }
        val treeMarker = "/tree/"
        if (raw.contains(treeMarker)) {
            val docId = raw.substringAfterLast(treeMarker).substringBefore("/document/")
            if (docId.startsWith("primary:", ignoreCase = true)) {
                val rel = docId.substringAfter(":").trim('/')
                return if (rel.isBlank()) "Memoria interna" else "Memoria interna/$rel"
            }
            if (docId.contains(":")) {
                val vol = docId.substringBefore(":")
                val rel = docId.substringAfter(":").trim('/')
                return if (rel.isBlank()) "Tarjeta SD ($vol)" else "Tarjeta SD ($vol)/$rel"
            }
        }
        val path = uri.path ?: raw
        if (path.startsWith("/storage/emulated/0")) {
            val rel = path.removePrefix("/storage/emulated/0").trim('/')
            return if (rel.isBlank()) "Memoria interna" else "Memoria interna/$rel"
        }
        val storagePrefix = "/storage/"
        if (path.startsWith(storagePrefix)) {
            val rest = path.removePrefix(storagePrefix)
            val vol = rest.substringBefore('/')
            val rel = rest.substringAfter('/', "").trim('/')
            if (vol.isNotBlank() && vol != "emulated" && vol != "self") {
                return if (rel.isBlank()) "Tarjeta SD ($vol)" else "Tarjeta SD ($vol)/$rel"
            }
        }
        return path
    }

    /**
     * Obtiene la ruta raíz configurada en formato String.
     */
    fun getRomsRootPath(): String? = romsRootPathUriStr

    fun getSecondaryRomsRootPath(): String? = secondaryRomsRootPathUriStr

    /**
     * Resuelve el directorio físico de la carpeta raíz secundaria de ROMs si está configurada.
     */
    private fun resolveEffectiveSecondaryPhysicalRoot(): File? {
        val secStr = secondaryRomsRootPathUriStr?.takeIf { it.isNotBlank() } ?: return null
        if (cachedSecPhysRootKey == secStr) {
            val existing = cachedSecPhysRootFile
            if (existing == null || (existing.exists() && existing.isDirectory && existing.canRead())) {
                return existing
            }
        }
        val configured = try { BoxartManager.resolveDirectoryFromUri(Uri.parse(secStr)) } catch (_: Exception) { null }
        val resolved = configured?.takeIf { it.exists() && it.isDirectory && it.canRead() }
        cachedSecPhysRootFile = resolved
        cachedSecPhysRootKey = secStr
        return resolved
    }

    /**
     * Resuelve el directorio físico de la carpeta raíz de ROMs configurada.
     * Si la carpeta configurada era temporal y ya no existe en disco, busca automáticamente
     * la carpeta "roms" / "Roms" en el mismo directorio padre o en el almacenamiento principal.
     */
    private fun resolveEffectivePhysicalRoot(): File? {
        val rootStr = romsRootPathUriStr
        val cacheKey = rootStr ?: "__NULL_ROOT__"
        if (cachedPhysRootKey == cacheKey) {
            val existing = cachedPhysRootFile
            if (existing == null || (existing.exists() && existing.isDirectory && existing.canRead())) {
                return existing
            }
        }
        var resolved: File? = null
        if (!rootStr.isNullOrBlank()) {
            val configuredRoot = try { BoxartManager.resolveDirectoryFromUri(Uri.parse(rootStr)) } catch (_: Exception) { null }
            if (configuredRoot != null) {
                if (configuredRoot.exists() && configuredRoot.isDirectory && configuredRoot.canRead()) {
                    resolved = configuredRoot
                } else {
                    // Si la carpeta configurada era temporal (p. ej. aaroms) y fue eliminada, buscar "roms" en su carpeta padre
                    val parent = configuredRoot.parentFile
                    if (parent != null && parent.exists() && parent.isDirectory && parent.canRead()) {
                        val siblingRoms = parent.listFiles()?.firstOrNull {
                            it.isDirectory && it.canRead() && it.name.equals("roms", ignoreCase = true)
                        }
                        if (siblingRoms != null && siblingRoms.exists()) {
                            resolved = siblingRoms
                        }
                    }
                }
            }
        }
        if (resolved == null && rootStr.isNullOrBlank()) {
            val candidates = listOf(
                File("/storage/emulated/0/Emuladores/roms"),
                File("/storage/emulated/0/Emuladores/Roms"),
                File("/storage/emulated/0/roms"),
                File("/storage/emulated/0/Roms"),
                File("/storage/emulated/0/RetroEMU/roms")
            )
            resolved = candidates.firstOrNull { it.exists() && it.isDirectory && it.canRead() }
        }
        cachedPhysRootFile = resolved
        cachedPhysRootKey = cacheKey
        return resolved
    }

    /**
     * Verifica que un URI de carpeta sea válido para el sistema indicado:
     * 1. Que exista realmente en disco (descarta carpetas temporales borradas).
     * 2. Si hay una carpeta raíz de ROMs configurada (principal o secundaria) y activa, que pertenezca a alguna de dichas raíces.
     * 3. Que no apunte a la carpeta de otro sistema distinto (p. ej., neogeocd para neogeo o viceversa).
     */
    fun isUriValidForSystem(uri: Uri?, systemId: String, isExplicitUserOverride: Boolean = false): Boolean {
        if (uri == null) return false
        val canonicalId = normalizeSystemId(systemId)
        val isExplicit = isExplicitUserOverride || explicitCustomSystemUris[canonicalId] == uri

        val decoded = try {
            Uri.decode(Uri.decode(uri.toString()))
        } catch (_: Exception) {
            try { Uri.decode(uri.toString()) } catch (_: Exception) { uri.toString() }
        }
        val clean = decoded.lowercase().substringBefore('?').replace('\\', '/').replace(':', '/').trimEnd('/')
        val lastSeg = clean.substringAfterLast('/').trim()
        val parentSeg = clean.substringBeforeLast('/', "").substringAfterLast('/').trim()

        val physRoot = resolveEffectivePhysicalRoot()
        val secPhysRoot = resolveEffectiveSecondaryPhysicalRoot()
        val physDir = try { BoxartManager.resolveDirectoryFromUri(uri) } catch (_: Exception) { null }
        // Solo validar existencia física si el URI es file:// o apunta a una raíz con acceso File directo real (evita falsos negativos en SD/USB vía SAF)
        val physDirPath = physDir?.absolutePath ?: ""
        val isUnderReadableRoot = (physRoot != null && physDirPath.startsWith(physRoot.absolutePath)) ||
            (secPhysRoot != null && physDirPath.startsWith(secPhysRoot.absolutePath)) ||
            (physDirPath.startsWith("/storage/emulated/") && physRoot != null && physRoot.canRead())
        val canTrustPhysicalExistence = uri.scheme == "file" || isUnderReadableRoot
        if (canTrustPhysicalExistence && physDir != null && (!physDir.exists() || !physDir.isDirectory)) {
            return false
        }

        val folderName = (physDir?.name ?: lastSeg).lowercase().trim()
        val matchesOwn = matchesSystemFolderName(folderName, canonicalId) ||
            (canonicalId == "megadrive_msu" && parentSeg.isNotBlank() && matchesSystemFolderName(parentSeg, "genesis") && isNestedSubfolderNameForSystem(folderName, "megadrive_msu")) ||
            (canonicalId == "pcenginecd" && parentSeg.isNotBlank() && matchesSystemFolderName(parentSeg, "pce") && isNestedSubfolderNameForSystem(folderName, "pcenginecd"))

        if (!isExplicit) {
            // Protección explícita cruzada entre sistemas hermanos
            if (canonicalId == "neogeo") {
                val neocdAliases = getAliasesForSystem("neogeocd").map { it.lowercase().trim() }.toSet()
                if (folderName in neocdAliases || lastSeg in neocdAliases ||
                    folderName.contains("neogeocd") || folderName.contains("neocd") || folderName.contains("ngcd") ||
                    lastSeg.contains("neogeocd") || lastSeg.contains("neocd") || lastSeg.contains("ngcd")
                ) {
                    return false
                }
            } else if (canonicalId == "neogeocd") {
                val neogeoAliases = getAliasesForSystem("neogeo").map { it.lowercase().trim() }.toSet()
                if (folderName in neogeoAliases || lastSeg in neogeoAliases) {
                    return false
                }
            } else if (canonicalId == "pce") {
                if (isPceCdIdentifier(folderName) || isPceCdIdentifier(lastSeg)) {
                    return false
                }
            } else if (canonicalId == "pcenginecd") {
                val pceAliases = getAliasesForSystem("pce").map { it.lowercase().trim() }.toSet()
                if (!matchesOwn && (folderName in pceAliases || lastSeg in pceAliases)) {
                    return false
                }
            } else if (canonicalId == "genesis") {
                if (isMdMsuIdentifier(folderName) || isMdMsuIdentifier(lastSeg)) {
                    return false
                }
            } else if (canonicalId == "megadrive_msu") {
                val genesisAliases = getAliasesForSystem("genesis").map { it.lowercase().trim() }.toSet()
                if (!matchesOwn && (folderName in genesisAliases || lastSeg in genesisAliases)) {
                    return false
                }
            } else if (canonicalId == "snes") {
                if (isSnesMsu1Identifier(folderName) || isSatellaviewIdentifier(folderName) || isSufamiIdentifier(folderName)) {
                    return false
                }
            }

            // Si el nombre de la carpeta coincide con otro sistema diferente del registro, rechazarlo
            if (folderName.isNotEmpty() && !matchesOwn) {
                for ((otherSys, _) in systemFolderAliases) {
                    val otherCanon = normalizeSystemId(otherSys)
                    if (otherCanon != canonicalId && matchesSystemFolderName(folderName, otherCanon)) {
                        return false
                    }
                }
            }

            // Validar respecto a las carpetas raíz de ROMs configuradas (principal o secundaria):
            // 1. No permitir que una raíz global de ROMs se tome como carpeta individual salvo que se llame igual que el sistema
            // 2. Si existe raíz configurada con su propia estructura, descartar URIs antiguos fuera de ambas raíces
            val rootStr = romsRootPathUriStr
            val secRootStr = secondaryRomsRootPathUriStr
            if (!rootStr.isNullOrBlank() && uri.toString() == rootStr && !matchesOwn) {
                return false
            }
            if (!secRootStr.isNullOrBlank() && uri.toString() == secRootStr && !matchesOwn) {
                return false
            }
            if (physDir != null && ((physRoot != null && physRoot.exists()) || (secPhysRoot != null && secPhysRoot.exists()))) {
                try {
                    val dirCanon = physDir.canonicalPath
                    val rootCanon = physRoot?.takeIf { it.exists() }?.canonicalPath
                    val secRootCanon = secPhysRoot?.takeIf { it.exists() }?.canonicalPath
                    if (((rootCanon != null && dirCanon == rootCanon) || (secRootCanon != null && dirCanon == secRootCanon)) && !matchesOwn) {
                        return false
                    }
                    val insidePrimary = rootCanon != null && (dirCanon.startsWith("$rootCanon/") || dirCanon == rootCanon)
                    val insideSecondary = secRootCanon != null && (dirCanon.startsWith("$secRootCanon/") || dirCanon == secRootCanon)
                    if (!insidePrimary && !insideSecondary) {
                        return false
                    }
                } catch (_: Exception) {}
            }
        }

        return true
    }

    private fun resolveDirectoryUriInRoot(
        context: Context,
        rootStr: String?,
        effectivePhysicalRoot: File?,
        systemId: String,
        isSecondary: Boolean,
        autoCreate: Boolean
    ): Uri? {
        if (rootStr.isNullOrBlank() && effectivePhysicalRoot == null) return null
        return try {
            val aliases = getAliasesForSystem(systemId)
            val rootUri = if (!rootStr.isNullOrBlank()) Uri.parse(rootStr) else Uri.fromFile(effectivePhysicalRoot!!)

            var currentMap = if (isSecondary) cachedSecondarySubfolderUris else cachedSubfolderUris
            val cachedKeyRef = if (isSecondary) cachedSecondaryRootUriStr else cachedRootUriStr
            val isScannedRef = if (isSecondary) cachedSecondaryRootScanned else cachedRootScanned
            val cacheKey = effectivePhysicalRoot?.absolutePath ?: rootStr ?: ""
            if (cachedKeyRef != cacheKey || !isScannedRef) {
                synchronized(this) {
                    val latestMap = if (isSecondary) cachedSecondarySubfolderUris else cachedSubfolderUris
                    val latestKey = if (isSecondary) cachedSecondaryRootUriStr else cachedRootUriStr
                    val latestScanned = if (isSecondary) cachedSecondaryRootScanned else cachedRootScanned
                    if (latestKey != cacheKey || !latestScanned) {
                        val builtMap = mutableMapOf<String, Uri>()
                        if (effectivePhysicalRoot != null && effectivePhysicalRoot.exists() && effectivePhysicalRoot.isDirectory && effectivePhysicalRoot.canRead()) {
                            if (matchesSystemFolderName(effectivePhysicalRoot.name, systemId)) {
                                return Uri.fromFile(effectivePhysicalRoot)
                            }
                            effectivePhysicalRoot.listFiles()?.forEach { child ->
                                if (child.isDirectory && child.exists()) {
                                    val nameLower = child.name.lowercase().trim()
                                    if (nameLower.isNotBlank()) {
                                        builtMap[nameLower] = Uri.fromFile(child)
                                    }
                                }
                            }
                        }

                        if (builtMap.isEmpty()) {
                            val rootNameLower = SafFastHelper.getDirectoryDisplayName(context, rootUri)?.lowercase()?.trim()
                            if (!rootNameLower.isNullOrBlank() && matchesSystemFolderName(rootNameLower, systemId)) {
                                return rootUri
                            }
                            val rawPhysRoot = try { BoxartManager.resolveDirectoryFromUri(rootUri) } catch (_: Exception) { null }
                            val physCheckOk = rawPhysRoot == null || !rawPhysRoot.canRead() || rawPhysRoot.exists()
                            if (physCheckOk) {
                                val children = SafFastHelper.listChildren(context, rootUri)
                                for (child in children) {
                                    if (child.isDirectory) {
                                        val nameLower = child.name.lowercase().trim()
                                        if (nameLower.isNotBlank() && !builtMap.containsKey(nameLower)) {
                                            builtMap[nameLower] = child.uri
                                        }
                                    }
                                }
                            }
                        }

                        if (isSecondary) {
                            cachedSecondarySubfolderUris = builtMap
                            cachedSecondaryRootUriStr = cacheKey
                            cachedSecondaryRootScanned = true
                        } else {
                            cachedSubfolderUris = builtMap
                            cachedRootUriStr = cacheKey
                            cachedRootScanned = true
                        }
                        currentMap = builtMap
                    } else {
                        currentMap = latestMap
                    }
                }
            } else {
                if (effectivePhysicalRoot != null && matchesSystemFolderName(effectivePhysicalRoot.name, systemId)) {
                    return Uri.fromFile(effectivePhysicalRoot)
                }
            }

            // 1a. Coincidencia exacta por alias prioritario
            for (alias in aliases) {
                val matchedUri = currentMap[alias.lowercase().trim()]
                if (matchedUri != null && isUriValidForSystem(matchedUri, systemId)) {
                    return matchedUri
                }
            }

            // 1b. Coincidencia flexible/normalizada sobre todas las subcarpetas detectadas
            for ((folderLower, folderUri) in currentMap) {
                if (matchesSystemFolderName(folderLower, systemId) && isUriValidForSystem(folderUri, systemId)) {
                    return folderUri
                }
            }

            // Fallback directo a subcarpeta física
            if (effectivePhysicalRoot != null && effectivePhysicalRoot.exists() && effectivePhysicalRoot.isDirectory) {
                val children = effectivePhysicalRoot.listFiles()
                if (children != null) {
                    for (alias in aliases) {
                        val match = children.firstOrNull { it.isDirectory && it.name.equals(alias, ignoreCase = true) }
                        if (match != null) {
                            return Uri.fromFile(match)
                        }
                    }
                    val flexMatch = children.firstOrNull { it.isDirectory && matchesSystemFolderName(it.name, systemId) }
                    if (flexMatch != null) {
                        return Uri.fromFile(flexMatch)
                    }
                }
                findNestedPhysicalSubdir(effectivePhysicalRoot, systemId)?.let { nested ->
                    return Uri.fromFile(nested)
                }
            }

            // Fallback de subcarpeta anidada vía SAF (ej. megadrive/msu-md o pce/cd)
            val canonicalId = normalizeSystemId(systemId)
            if (canonicalId == "megadrive_msu" || canonicalId == "pcenginecd") {
                val parentSys = if (canonicalId == "megadrive_msu") "genesis" else "pce"
                val parentEntry = currentMap.entries.firstOrNull { (k, _) -> matchesSystemFolderName(k, parentSys) }
                if (parentEntry != null) {
                    findNestedSafSubdir(context, parentEntry.value, canonicalId)?.let { nestedUri ->
                        return nestedUri
                    }
                }
            }

            // Crear automáticamente si se solicita
            if (autoCreate) {
                val rootDoc = DocumentFile.fromTreeUri(context, rootUri) ?: return null
                val defaultName = aliases.firstOrNull() ?: systemId
                val newFolder = rootDoc.createDirectory(defaultName)
                if (newFolder != null) {
                    val updatedMap = currentMap.toMutableMap()
                    updatedMap[defaultName.lowercase().trim()] = newFolder.uri
                    if (isSecondary) {
                        cachedSecondarySubfolderUris = updatedMap
                    } else {
                        cachedSubfolderUris = updatedMap
                    }
                    return newFolder.uri
                }
            }
            null
        } catch (e: Exception) {
            Log.e("SystemPathResolver", "Error resolviendo subcarpeta SAF para $systemId: ${e.message}")
            null
        }
    }

    /**
     * Obtiene el Uri de SAF (DocumentTree) para la carpeta de un sistema específico
     * buscando primero en la raíz principal y luego en la ruta alternativa secundaria.
     */
    fun getRomDirectoryUri(context: Context, systemId: String, autoCreate: Boolean = false): Uri? {
        explicitCustomSystemUris[normalizeSystemId(systemId)]?.let { customUri ->
            if (isUriValidForSystem(customUri, systemId, isExplicitUserOverride = true)) {
                return customUri
            }
        }
        BoxartManager.getConfiguredFolderUri(systemId)?.let { configuredUri ->
            if (isUriValidForSystem(configuredUri, systemId)) {
                return configuredUri
            }
        }
        val primary = resolveDirectoryUriInRoot(
            context = context,
            rootStr = romsRootPathUriStr,
            effectivePhysicalRoot = resolveEffectivePhysicalRoot(),
            systemId = systemId,
            isSecondary = false,
            autoCreate = false
        )
        if (primary != null) return primary

        val secondary = resolveDirectoryUriInRoot(
            context = context,
            rootStr = secondaryRomsRootPathUriStr,
            effectivePhysicalRoot = resolveEffectiveSecondaryPhysicalRoot(),
            systemId = systemId,
            isSecondary = true,
            autoCreate = false
        )
        if (secondary != null) return secondary

        if (autoCreate) {
            return resolveDirectoryUriInRoot(
                context = context,
                rootStr = romsRootPathUriStr,
                effectivePhysicalRoot = resolveEffectivePhysicalRoot(),
                systemId = systemId,
                isSecondary = false,
                autoCreate = true
            )
        }
        return null
    }

    /**
     * Devuelve todas las carpetas URI donde existen ROMs de un sistema (raíz principal + secundaria si aplica).
     */
    fun getAllRomDirectoryUris(context: Context, systemId: String): List<Uri> {
        val result = mutableListOf<Uri>()
        val seenKeys = mutableSetOf<String>()
        fun addUnique(uri: Uri?) {
            if (uri == null) return
            val key = try {
                BoxartManager.resolveDirectoryFromUri(uri)?.canonicalPath?.lowercase()
            } catch (_: Exception) {
                null
            } ?: uri.toString().lowercase()
            if (seenKeys.add(key)) {
                result.add(uri)
            }
        }
        val normId = normalizeSystemId(systemId)
        val explicit = explicitCustomSystemUris[normId]?.takeIf {
            isUriValidForSystem(it, systemId, isExplicitUserOverride = true)
        }
        if (explicit != null) {
            addUnique(explicit)
        } else {
            BoxartManager.getConfiguredFolderUri(systemId)?.takeIf { isUriValidForSystem(it, systemId) }?.let {
                addUnique(it)
            }
            addUnique(
                resolveDirectoryUriInRoot(
                    context = context,
                    rootStr = romsRootPathUriStr,
                    effectivePhysicalRoot = resolveEffectivePhysicalRoot(),
                    systemId = systemId,
                    isSecondary = false,
                    autoCreate = false
                )
            )
        }
        if (!secondaryRomsRootPathUriStr.isNullOrBlank()) {
            addUnique(
                resolveDirectoryUriInRoot(
                    context = context,
                    rootStr = secondaryRomsRootPathUriStr,
                    effectivePhysicalRoot = resolveEffectiveSecondaryPhysicalRoot(),
                    systemId = systemId,
                    isSecondary = true,
                    autoCreate = false
                )
            )
        }
        return result
    }

    fun getEffectiveRomsRootDirectory(): File? = resolveEffectivePhysicalRoot()

    private fun resolvePhysicalDirectoryInRoot(physicalRoot: File, systemId: String, autoCreate: Boolean = false): File? {
        if (!physicalRoot.exists() || !physicalRoot.isDirectory) return null
        val aliases = getAliasesForSystem(systemId)
        if (matchesSystemFolderName(physicalRoot.name, systemId)) {
            return physicalRoot
        }
        for (alias in aliases) {
            val candidate = File(physicalRoot, alias)
            if (candidate.exists() && candidate.isDirectory) {
                return candidate
            }
        }
        val children = physicalRoot.listFiles()
        if (children != null) {
            for (child in children) {
                if (child.isDirectory && aliases.any { it.equals(child.name, ignoreCase = true) }) {
                    return child
                }
            }
            for (child in children) {
                if (child.isDirectory && matchesSystemFolderName(child.name, systemId)) {
                    return child
                }
            }
        }
        findNestedPhysicalSubdir(physicalRoot, systemId)?.let { return it }
        if (autoCreate && physicalRoot.canWrite()) {
            val defaultName = aliases.firstOrNull() ?: systemId
            val newDir = File(physicalRoot, defaultName)
            if (newDir.exists() || newDir.mkdirs()) {
                return newDir
            }
        }
        return null
    }

    /**
     * Proporciona a cada sistema su carpeta de ROMs correspondiente (java.io.File).
     * REGLA ESTRICTA: Resuelve desde carpeta personalizada, raíz principal o raíz secundaria.
     */
    fun getRomDirectory(context: Context, systemId: String, autoCreate: Boolean = false): File? {
        // 0. Prioridad absoluta: ruta personalizada explícitamente por el usuario para este sistema
        explicitCustomSystemUris[normalizeSystemId(systemId)]?.let { customUri ->
            if (isUriValidForSystem(customUri, systemId, isExplicitUserOverride = true)) {
                try {
                    val customDir = BoxartManager.resolveDirectoryFromUri(customUri)
                    if (customDir != null && customDir.exists() && customDir.isDirectory) {
                        return customDir
                    }
                } catch (_: Exception) {}
            }
        }

        // 1. Prioridad: carpeta configurada individualmente para este sistema (validada)
        BoxartManager.getConfiguredFolderUri(systemId)?.let { configuredUri ->
            if (isUriValidForSystem(configuredUri, systemId)) {
                try {
                    val configuredDir = BoxartManager.resolveDirectoryFromUri(configuredUri)
                    if (configuredDir != null && configuredDir.exists() && configuredDir.isDirectory) {
                        return configuredDir
                    }
                } catch (_: Exception) {}
            }
        }

        // 2. Resolver dentro de la carpeta raíz principal o secundaria
        val physicalRoot = resolveEffectivePhysicalRoot()
        if (physicalRoot != null) {
            resolvePhysicalDirectoryInRoot(physicalRoot, systemId, autoCreate = false)?.let { return it }
        }

        val secondaryPhysicalRoot = resolveEffectiveSecondaryPhysicalRoot()
        if (secondaryPhysicalRoot != null) {
            resolvePhysicalDirectoryInRoot(secondaryPhysicalRoot, systemId, autoCreate = false)?.let { return it }
        }

        if (autoCreate && physicalRoot != null) {
            resolvePhysicalDirectoryInRoot(physicalRoot, systemId, autoCreate = true)?.let { return it }
        }

        if ((physicalRoot == null || !physicalRoot.exists()) && (secondaryPhysicalRoot == null || !secondaryPhysicalRoot.exists())) {
            val appExt = context.getExternalFilesDir(null)
            val candidates = listOfNotNull(
                File("/storage/emulated/0/RetroEMU/roms/$systemId"),
                File("/storage/emulated/0/RetroEMU/$systemId"),
                appExt?.let { File(it, "roms/$systemId") },
                appExt?.let { File(it, systemId) }
            )
            for (c in candidates) {
                if (c.exists() && c.isDirectory) return c
            }
            if (autoCreate) {
                val fallbackBase = appExt?.let { File(it, "roms/$systemId") } ?: File("/storage/emulated/0/RetroEMU/roms/$systemId")
                if (fallbackBase.exists() || fallbackBase.mkdirs()) return fallbackBase
            }
        }
        return null
    }

    /**
     * Comprueba si el sistema tiene su subcarpeta creada en el disco/raíz.
     */
    fun hasSystemDirectory(context: Context, systemId: String): Boolean {
        val dir = getRomDirectory(context, systemId, autoCreate = false)
        if (dir != null && dir.exists() && dir.isDirectory) return true
        val uri = getRomDirectoryUri(context, systemId)
        return uri != null
    }

    /**
     * Comprueba de forma ultra ligera (estilo EmulationStation / ES-DE) si un sistema tiene contenido jugable.
     * Regla estricta del usuario:
     * Si un sistema no tiene gamelist.xml (> 0 bytes) ni ROMs jugables, NO debe aparecer en la biblioteca.
     */
    private fun hasRomInSafUri(context: Context, dirUri: Uri, extensions: List<String>, depth: Int = 0): Boolean {
        if (depth > 2) return false
        val children = try { SafFastHelper.listChildren(context, dirUri) } catch (_: Exception) { emptyList() }
        for (child in children) {
            if (!child.isDirectory) {
                if (extensions.any { ext -> child.name.endsWith(ext, ignoreCase = true) }) return true
            } else {
                if (hasRomInSafUri(context, child.uri, extensions, depth + 1)) return true
            }
        }
        return false
    }

    fun isSystemActive(context: Context, system: RetroSystem): Boolean {
        // 1. Verificar directorio físico del sistema
        val systemDir = getRomDirectory(context, system.id, autoCreate = false)
        if (systemDir != null && systemDir.exists() && systemDir.isDirectory && systemDir.canRead()) {
            // Si existe gamelist.xml válido -> Incluir inmediatamente
            val gamelistFile = File(systemDir, "gamelist.xml")
            if (gamelistFile.exists() && gamelistFile.isFile && gamelistFile.length() > 0) {
                return true
            }

            // Comprobar si hay al menos una ROM en disco físico (recursivo)
            try {
                val hasRom = systemDir.walkTopDown().maxDepth(3).any { file ->
                    file.isFile && system.extensions.any { ext ->
                        file.name.endsWith(ext, ignoreCase = true)
                    }
                }
                if (hasRom) return true
            } catch (e: Exception) {
                Log.e("SystemPathResolver", "Error verificando ROMs en disco para ${system.id}: ${e.message}")
            }
        }

        // 2. Comprobar subcarpeta bajo SAF romsRootPath
        try {
            val sysUri = getRomDirectoryUri(context, system.id)
            if (sysUri != null && SafFastHelper.isDirectoryAccessible(context, sysUri)) {
                val gamelistChild = SafFastHelper.findChildByName(context, sysUri, "gamelist.xml")
                if (gamelistChild != null && !gamelistChild.isDirectory && gamelistChild.sizeBytes > 0) {
                    return true
                }
                if (hasRomInSafUri(context, sysUri, system.extensions)) return true
            }
        } catch (e: Exception) {
            Log.e("SystemPathResolver", "Error verificando SAF para ${system.id}: ${e.message}")
        }

        // 3. Comprobar URI SAF configurado individualmente para este sistema
        try {
            val individualUri = BoxartManager.getConfiguredFolderUri(system.id)
            if (individualUri != null && SafFastHelper.isDirectoryAccessible(context, individualUri)) {
                val gamelistChild = SafFastHelper.findChildByName(context, individualUri, "gamelist.xml")
                if (gamelistChild != null && !gamelistChild.isDirectory && gamelistChild.sizeBytes > 0) {
                    return true
                }
                if (hasRomInSafUri(context, individualUri, system.extensions)) return true
            }
        } catch (e: Exception) {
            Log.e("SystemPathResolver", "Error verificando URI individual para ${system.id}: ${e.message}")
        }

        return false
    }

    /**
     * Recibe la lista maestra de definiciones de sistemas y devuelve únicamente los sistemas activos
     * de forma ultra rápida y sin bloqueos de SAF.
     */
    fun getActiveSystems(
        context: Context,
        masterList: List<RetroSystem> = RetroSystemRegistry.systems
    ): List<RetroSystem> {
        fun collectSubfolderNames(rootStr: String?, physRoot: File?, isSecondary: Boolean): Set<String>? {
            if (physRoot != null && physRoot.exists() && physRoot.isDirectory && physRoot.canRead()) {
                return physRoot.listFiles()?.filter { it.isDirectory }?.map { it.name.lowercase() }?.toSet() ?: emptySet()
            }
            val isScanned = if (isSecondary) cachedSecondaryRootScanned else cachedRootScanned
            val cachedMap = if (isSecondary) cachedSecondarySubfolderUris else cachedSubfolderUris
            val cachedKey = if (isSecondary) cachedSecondaryRootUriStr else cachedRootUriStr
            if (isScanned && cachedKey == (physRoot?.absolutePath ?: rootStr ?: "")) {
                return cachedMap.keys
            }
            if (!rootStr.isNullOrBlank()) {
                return try {
                    val parsed = Uri.parse(rootStr)
                    val children = SafFastHelper.listChildren(context, parsed)
                    children.filter { it.isDirectory }.map { it.name.lowercase() }.toSet()
                } catch (_: Exception) {
                    null
                }
            }
            return null
        }

        val physicalRoot = resolveEffectivePhysicalRoot()
        val secondaryPhysicalRoot = resolveEffectiveSecondaryPhysicalRoot()
        val primaryNames = collectSubfolderNames(romsRootPathUriStr, physicalRoot, isSecondary = false)
        val secondaryNames = collectSubfolderNames(secondaryRomsRootPathUriStr, secondaryPhysicalRoot, isSecondary = true)
        val combinedNames = when {
            primaryNames != null && secondaryNames != null -> primaryNames + secondaryNames
            primaryNames != null -> primaryNames
            secondaryNames != null -> secondaryNames
            else -> null
        }

        return masterList.filter { system ->
            val hasExplicitCustom = explicitCustomSystemUris[normalizeSystemId(system.id)] != null
            if (combinedNames != null) {
                combinedNames.any { matchesSystemFolderName(it, system.id) } ||
                (physicalRoot != null && findNestedPhysicalSubdir(physicalRoot, system.id) != null) ||
                (secondaryPhysicalRoot != null && findNestedPhysicalSubdir(secondaryPhysicalRoot, system.id) != null) ||
                hasExplicitCustom ||
                BoxartManager.getConfiguredFolderUri(system.id) != null
            } else {
                isSystemActive(context, system)
            }
        }
    }

    /**
     * Normaliza el identificador del sistema para que coincida con los nombres canónicos de carpetas.
     */
    fun normalizeSystemId(systemId: String): String {
        val lower = systemId.lowercase().trim()
        if (isMdMsuIdentifier(lower)) return "megadrive_msu"
        if (isPceCdIdentifier(lower)) return "pcenginecd"
        if (isSatellaviewIdentifier(lower)) return "satellaview"
        if (isSufamiIdentifier(lower)) return "sufami"
        if (isSnesMsu1Identifier(lower)) return "snes_msu1"
        return when (lower) {
            "megadrive", "genesis", "md" -> "genesis"
            "supergrafx", "sgx" -> "supergrafx"
            "wonderswancolor", "wsc", "wswanc" -> "wsc"
            "wonderswan", "ws", "wswan" -> "ws"
            "mastersystem", "sms" -> "sms"
            "sg1000", "sg-1000", "sega_sg1000", "segasg1000", "sega-sg1000", "sega_sg-1000", "sg_1000", "sega sg-1000", "sc3000", "sc-3000" -> "sg1000"
            "gamegear", "gg" -> "gamegear"
            "sega32x", "32x" -> "sega32x"
            "segacd", "sega_cd", "megacd", "mega_cd", "scd", "mcd" -> "segacd"
            "pcengine", "pce", "tg16", "turbografx", "turbografx16", "turbografx-16", "pc engine" -> "pce"
            "ngp", "neogeopocket" -> "ngp"
            "ngpc", "neogeopocketcolor" -> "ngpc"
            "atari2600", "a2600", "atari" -> "atari2600"
            "atari5200", "a5200" -> "atari5200"
            "atari7800", "a7800" -> "atari7800"
            "lynx", "atarilynx" -> "lynx"
            "cps1", "cps-1" -> "cps1"
            "cps2", "cps-2" -> "cps2"
            "cps3", "cps-3" -> "cps3"
            "n64", "nintendo64", "z64", "v64" -> "n64"
            "psx", "ps1", "playstation", "psone" -> "psx"
            "dreamcast", "dc", "sega_dreamcast", "segadreamcast", "sega dreamcast" -> "dreamcast"
            "saturn", "sega_saturn", "segasaturn", "sega saturn" -> "saturn"
            "nds", "ds", "nintendods", "nintendo_ds", "nintendo-ds" -> "nds"
            "3ds", "n3ds", "nintendo3ds", "nintendo_3ds", "nintendo-3ds", "nintendo 3ds" -> "n3ds"
            "psp", "sonypsp", "sony_psp", "sony-psp", "sony psp", "playstationportable", "playstation_portable", "playstation-portable", "playstation portable" -> "psp"
            "neogeo", "neo_geo", "neo-geo", "neo geo", "ng", "neogeoaes", "neogeomvs", "aes", "mvs", "snk_neogeo", "snk-neogeo", "snkneogeo", "snk neo geo", "snk - neo geo" -> "neogeo"
            "neogeocd", "neocd", "neo_geo_cd", "neo-geo-cd", "neogeo_cd", "neogeo-cd", "neogeo cd", "neo geo cd", "ngcd", "neocdz", "neogeocdz", "snk_neogeocd", "snk-neogeocd", "snkneogeocd", "snk neo geo cd", "snk - neo geo cd" -> "neogeocd"
            "naomi2", "seganaomi2", "sega_naomi2", "sega-naomi2", "sega_naomi_2", "sega-naomi-2", "sega naomi 2", "naomi 2", "naomi_2", "naomi-2" -> "naomi2"
            "naomi", "seganaomi", "sega_naomi", "sega-naomi", "sega naomi", "naomi1", "naomigd", "naomi_gd" -> "naomi"
            "atomiswave", "awave", "sammy_atomiswave", "sammy-atomiswave", "sammy atomiswave", "sammyatomiswave" -> "atomiswave"
            "triforce", "sega_triforce", "sega-triforce", "sega triforce", "seganamcotriforce", "namco_triforce", "gc_triforce" -> "triforce"
            "gchd", "gc_hd", "gc-hd", "gamecubehd", "gamecube_hd", "gamecube-hd", "gamecube hd", "nintendo gamecube hd", "nintendo_gamecube_hd" -> "gchd"
            "gc", "gamecube", "nintendo_gamecube", "nintendo-gamecube", "nintendogamecube", "nintendo gamecube" -> "gc"
            "wii", "nintendo_wii", "nintendo-wii", "nintendowii", "nintendo wii" -> "wii"
            else -> lower
        }
    }

    /**
     * Evalúa estrictamente los nombres de las carpetas contenedoras en una ruta o URI
     * ANTES de evaluar cualquier extensión de archivo.
     * Orden de prioridad para carpetas de sistemas de disco y cartucho:
     * - "/dreamcast/" o "/dc/" -> "DREAMCAST" (Flycast)
     * - "/psx/" o "/ps1/" o "/playstation/" -> "PSX" (SwanStation / PCSX)
     * - "/segacd/" o "/scd/" -> "MD" (Sega CD - Genesis Plus GX)
     * - "/pce/" o "/pcengine/" -> "PCE" (PC Engine - Beetle PCE)
     * - "/saturn/" -> "SATURN" (Sega Saturn - YabaSanshiro / Beetle Saturn)
     */
    fun resolveFolderSystemFromPath(pathOrUri: String): String? {
        if (pathOrUri.isBlank()) return null
        val decoded = try {
            Uri.decode(Uri.decode(pathOrUri))
        } catch (_: Exception) {
            try { Uri.decode(pathOrUri) } catch (_: Exception) { pathOrUri }
        }
        val clean = decoded.lowercase().substringBefore('?').replace('\\', '/').replace(':', '/')
        val dirPart = if (clean.contains('/')) clean.substringBeforeLast('/') else clean
        val p = "/" + dirPart.trim('/') + "/"
        val full = "/" + clean.trim('/') + "/"

        fun hasFolder(vararg folders: String): Boolean {
            return folders.any { folder ->
                val token = "/${folder.lowercase().trim('/')}/"
                p.contains(token) || full.contains(token)
            }
        }

        return when {
            // 1. Sega Dreamcast (NUNCA asignar PSX para rutas dentro de /dreamcast/ o /dc/)
            hasFolder("dreamcast", "dc", "sega_dreamcast", "segadreamcast", "sega dreamcast", "sega-dreamcast") -> "DREAMCAST"
            // 2. Sony PlayStation
            hasFolder("psx", "ps1", "playstation", "psone", "sony_playstation", "sonyplaystation", "psxroms", "ps") -> "PSX"
            // 3. Sega CD / Mega-CD
            hasFolder("segacd", "scd", "sega_cd", "megacd", "mega_cd", "sega-cd", "mega-cd", "mcd") -> "SEGACD"
            // 4. PC Engine CD / TurboGrafx-CD (evaluar ANTES de PC Engine HuCard)
            dirPart.split('/').any { seg -> seg.trim().isNotBlank() && isPceCdIdentifier(seg) } ||
                clean.split('/').any { seg -> seg.trim().isNotBlank() && isPceCdIdentifier(seg) } -> "PCECD"
            // 4b. PC Engine / TurboGrafx-16
            hasFolder("pce", "pcengine", "turbografx", "turbografx16", "turbo_grafx_16", "turbografx-16", "tg16", "pc engine") -> "PCE"
            // 5. Sega Saturn
            hasFolder("saturn", "sega_saturn", "segasaturn", "sega-saturn", "sega saturn") -> "SATURN"
            // 6. Resto de sistemas por carpeta contenedora
            hasFolder("sega32x", "32x", "sega_32x") -> "32X"
            dirPart.split('/').any { seg -> seg.trim().isNotBlank() && isMdMsuIdentifier(seg) } ||
                clean.split('/').any { seg -> seg.trim().isNotBlank() && isMdMsuIdentifier(seg) } -> "MEGADRIVE_MSU"
            dirPart.split('/').any { seg -> seg.trim().isNotBlank() && isSatellaviewIdentifier(seg) } -> "SATELLAVIEW"
            dirPart.split('/').any { seg -> seg.trim().isNotBlank() && isSufamiIdentifier(seg) } -> "SUFAMI"
            hasFolder("snes_msu1", "snesmsu", "snes-msu", "msu1", "msu") -> "SNES_MSU1"
            hasFolder("snes", "sfc", "superfamicom", "super_nintendo", "supernintendo") -> "SNES"
            hasFolder("gba", "gameboyadvance", "gameboy_advance", "gbadvance", "agb") -> "GBA"
            hasFolder("gbc", "gameboycolor", "gameboy_color", "gbcolor") -> "GBC"
            hasFolder("gb", "gameboy", "dmg") -> "GB"
            hasFolder("nes", "fc", "famicom", "nintendones") -> "NES"
            hasFolder("megadrive", "genesis", "md", "sega_genesis", "segagenesis", "sega_megadrive", "segamegadrive", "megadrive2", "sega_md") -> "MD"
            hasFolder("mastersystem", "sms", "sega_master_system", "segamastersystem", "sega_sms") -> "SMS"
            hasFolder("sg1000", "sg-1000", "sega_sg1000", "segasg1000", "sega-sg1000", "sega_sg-1000", "sg_1000", "sega sg-1000", "sc3000", "sc-3000") -> "SG1000"
            hasFolder("gamegear", "gg", "sega_game_gear", "segagamegear", "segagg") -> "GG"
            hasFolder("supergrafx", "sgx", "pce_supergrafx") -> "SGX"
            hasFolder("ngpc", "neogeopocketcolor", "neo_geo_pocket_color", "ngpc_color") -> "NGPC"
            hasFolder("ngp", "neogeopocket", "neo_geo_pocket") -> "NGP"
            hasFolder("wonderswancolor", "wsc", "wswanc", "wswan_color") -> "WSC"
            hasFolder("wonderswan", "ws", "wswan") -> "WS"
            hasFolder("n64", "nintendo64", "nintendo_64", "nintendo-64", "nintendo 64") -> "N64"
            hasFolder("atari2600", "a2600", "atari_2600", "atari-2600", "atari26", "2600") -> "ATARI2600"
            hasFolder("atari5200", "a5200", "atari_5200", "atari-5200", "atari52", "5200") -> "ATARI5200"
            hasFolder("atari7800", "a7800", "atari_7800", "atari-7800", "atari78", "7800") -> "ATARI7800"
            hasFolder("lynx", "atarilynx", "atari_lynx", "atari-lynx") -> "LYNX"
            hasFolder("neogeocd", "neocd", "neo_geo_cd", "neo-geo-cd", "neogeo_cd", "neogeo-cd", "neogeo cd", "neo geo cd", "snk_neogeocd", "snk-neogeocd", "snkneogeocd", "snk neo geo cd", "snk - neo geo cd", "neocdz", "neogeocdz", "ngcd") -> {
                val fileExt = clean.substringAfterLast('/', "").substringAfterLast('.', "")
                if (fileExt in setOf("zip", "7z", "neo")) "NEOGEO" else "NEOGEOCD"
            }
            hasFolder("neogeo", "neo_geo", "neo-geo", "neo geo", "aes", "mvs", "snk_neogeo", "snk-neogeo", "snkneogeo", "snk neo geo", "snk - neo geo", "ng") -> {
                val fileExt = clean.substringAfterLast('/', "").substringAfterLast('.', "")
                if (fileExt in setOf("chd", "cue", "ccd", "iso")) "NEOGEOCD" else "NEOGEO"
            }
            hasFolder("naomi2", "seganaomi2", "sega_naomi2", "sega-naomi2", "sega_naomi_2", "sega-naomi-2", "sega naomi 2", "naomi 2", "naomi_2", "naomi-2") -> "NAOMI2"
            hasFolder("naomi", "seganaomi", "sega_naomi", "sega-naomi", "sega naomi", "naomi1", "naomigd", "naomi_gd") -> "NAOMI"
            hasFolder("atomiswave", "awave", "sammy_atomiswave", "sammy-atomiswave", "sammy atomiswave", "sammyatomiswave") -> "ATOMISWAVE"
            hasFolder("triforce", "sega_triforce", "sega-triforce", "sega triforce", "seganamcotriforce", "namco_triforce", "gc_triforce") -> "TRIFORCE"
            hasFolder("gchd", "gc_hd", "gc-hd", "gamecubehd", "gamecube_hd", "gamecube-hd", "gamecube hd", "nintendo gamecube hd", "nintendo_gamecube_hd") -> "GCHD"
            hasFolder("gc", "gamecube", "nintendo_gamecube", "nintendo-gamecube", "nintendogamecube", "nintendo gamecube") -> "GC"
            hasFolder("wii", "nintendo_wii", "nintendo-wii", "nintendowii", "nintendo wii") -> "WII"
            hasFolder("cps3", "cps-3", "capcom3", "capcom-3") -> "CPS3"
            hasFolder("cps2", "cps-2", "capcom2", "capcom-2") -> "CPS2"
            hasFolder("cps1", "cps-1", "capcom1", "capcom-1") -> "CPS1"
            hasFolder("3ds", "n3ds", "nintendo3ds", "nintendo_3ds", "nintendo-3ds", "nintendo 3ds", "3dsroms") -> "3DS"
            hasFolder("psp", "sonypsp", "sony_psp", "sony-psp", "sony psp", "playstationportable", "playstation_portable", "playstation-portable", "playstation portable", "psproms") -> "PSP"
            hasFolder("nds", "ds", "nintendods", "nintendo_ds", "nintendo-ds", "nintendo ds", "ndsroms") -> "NDS"
            else -> null
        }
    }

    /**
     * Detecta el sistema a partir de la ruta/URI priorizando SIEMPRE la carpeta contenedora
     * antes de evaluar la extensión del archivo (especialmente para extensiones compartidas
     * como .chd, .iso, .bin, .cue, .pbp).
     */
    fun resolveSystemFromPath(pathOrUri: String, extOverride: String? = null): String? {
        val decoded = try {
            Uri.decode(Uri.decode(pathOrUri))
        } catch (_: Exception) {
            try { Uri.decode(pathOrUri) } catch (_: Exception) { pathOrUri }
        }
        val cleanLower = decoded.lowercase().substringBefore('?')
        val ext = (extOverride?.lowercase()?.trim()?.trimStart('.')?.takeIf { it.isNotBlank() }
            ?: cleanLower.substringAfterLast('.', ""))
        val isNeoGeoCdDiscExt = ext in setOf("chd", "cue", "ccd", "iso")
        val isNeoGeoCartExt = ext in setOf("zip", "7z", "neo")

        val folderSystem = resolveFolderSystemFromPath(pathOrUri)
        if (folderSystem != null && folderSystem !in listOf("ARCADE", "FBA", "MAME")) {
            return when {
                folderSystem == "NEOGEO" && isNeoGeoCdDiscExt -> "NEOGEOCD"
                folderSystem == "NEOGEOCD" && isNeoGeoCartExt -> "NEOGEO"
                else -> folderSystem
            }
        }

        if (folderSystem != null) return folderSystem

        // 2. Fallback por extensión únicamente cuando la carpeta no coincide con ningún sistema conocido
        return when (ext) {
            "cdi", "gdi" -> "DREAMCAST"
            "gchd" -> "GCHD"
            "wbfs", "wad" -> "WII"
            "gcm", "gcz" -> when {
                cleanLower.contains("triforce") -> "TRIFORCE"
                cleanLower.contains("wii") -> "WII"
                else -> "GC"
            }
            "rvz", "ciso", "wia", "dol", "elf" -> {
                when {
                    cleanLower.contains("triforce") -> "TRIFORCE"
                    cleanLower.contains("gchd") || cleanLower.contains("gamecubehd") || cleanLower.contains("gc_hd") -> "GCHD"
                    cleanLower.contains("wii") -> "WII"
                    else -> "GC"
                }
            }
            "32x" -> "32X"
            "bs" -> "SATELLAVIEW"
            "st" -> "SUFAMI"
            "msu", "pcm" -> if (isMdMsuIdentifier(cleanLower)) "MEGADRIVE_MSU" else "SNES_MSU1"
            "sfc", "smc", "fig", "swc" -> "SNES"
            "gba", "agb" -> "GBA"
            "gbc" -> "GBC"
            "gb" -> "GB"
            "nes", "fds", "unf", "unif", "fc" -> "NES"
            "md", "gen", "smd" -> "MD"
            "sms" -> "SMS"
            "sg", "sc", "sf7", "mv" -> "SG1000"
            "gg" -> "GG"
            "pce", "tg16" -> "PCE"
            "sgx" -> "SGX"
            "ngpc", "ngc" -> "NGPC"
            "ngp" -> "NGP"
            "wsc" -> "WSC"
            "ws" -> "WS"
            "n64", "v64", "z64" -> "N64"
            "a26" -> "ATARI2600"
            "a52" -> "ATARI5200"
            "a78" -> "ATARI7800"
            "lnx", "lyx" -> "LYNX"
            "3ds", "cia", "cxi", "cci", "app", "3dsx", "axf" -> "3DS"
            "cso", "prx" -> "PSP"
            "nds", "dsi", "ids" -> "NDS"
            "neo" -> "NEOGEO"
            "chd", "iso", "bin", "cue", "pbp", "ccd", "img", "m3u" -> {
                when {
                    cleanLower.contains("/psp/") || cleanLower.contains("sony_psp") || cleanLower.contains("playstationportable") || cleanLower.contains("playstation_portable") || cleanLower.contains("playstation portable") -> "PSP"
                    cleanLower.contains("triforce") -> "TRIFORCE"
                    cleanLower.contains("gchd") || cleanLower.contains("gamecubehd") || cleanLower.contains("gc_hd") -> "GCHD"
                    cleanLower.contains("gamecube") || cleanLower.contains("/gc/") -> "GC"
                    cleanLower.contains("/wii/") || cleanLower.contains("nintendo_wii") -> "WII"
                    cleanLower.contains("neogeocd") || cleanLower.contains("neocd") || cleanLower.contains("neo_geo_cd") || cleanLower.contains("neo-geo-cd") || cleanLower.contains("neogeo_cd") || cleanLower.contains("neogeo-cd") || cleanLower.contains("neo geo cd") || cleanLower.contains("neogeo cd") -> "NEOGEOCD"
                    cleanLower.contains("neogeo") || cleanLower.contains("neo_geo") || cleanLower.contains("neo-geo") || cleanLower.contains("neo geo") -> "NEOGEOCD"
                    cleanLower.contains("dreamcast") || cleanLower.contains("flycast") || cleanLower.contains("reicast") || cleanLower.contains("redream") -> "DREAMCAST"
                    cleanLower.contains("psx") || cleanLower.contains("ps1") || cleanLower.contains("playstation") -> "PSX"
                    isMdMsuIdentifier(cleanLower) -> "MEGADRIVE_MSU"
                    cleanLower.contains("segacd") || cleanLower.contains("sega cd") || cleanLower.contains("sega_cd") || cleanLower.contains("megacd") || cleanLower.contains("mega cd") || cleanLower.contains("mega_cd") -> "SEGACD"
                    isPceCdIdentifier(cleanLower) -> "PCECD"
                    cleanLower.contains("pcengine") || cleanLower.contains("pc engine") || cleanLower.contains("turbografx") -> "PCE"
                    cleanLower.contains("saturn") -> "SATURN"
                    else -> "PSX"
                }
            }
            else -> null
        }
    }

    data class DetectedSystemSummary(
        val systemId: String,
        val displayName: String,
        val folderName: String,
        val emoji: String,
        val uri: Uri
    )

    /**
     * Inspecciona una carpeta raíz SAF dada y detecta qué carpetas de sistemas están presentes.
     */
    fun inspectDetectedSystems(context: Context, rootUri: Uri): List<DetectedSystemSummary> {
        return try {
            val results = mutableListOf<DetectedSystemSummary>()
            val physRoot = try { BoxartManager.resolveDirectoryFromUri(rootUri) } catch (_: Exception) { null }
            val physChildren = if (physRoot != null && physRoot.exists() && physRoot.isDirectory && physRoot.canRead()) {
                physRoot.listFiles()?.filter { it.isDirectory && it.exists() }?.takeIf { it.isNotEmpty() }
            } else null

            if (physChildren != null) {
                for (sys in RetroSystemRegistry.systems) {
                    val aliases = getAliasesForSystem(sys.id)
                    val match = physChildren.firstOrNull { child -> aliases.any { it.equals(child.name, ignoreCase = true) } }
                        ?: physChildren.firstOrNull { child -> matchesSystemFolderName(child.name, sys.id) }
                        ?: findNestedPhysicalSubdir(physRoot!!, sys.id)
                    if (match != null) {
                        results.add(
                            DetectedSystemSummary(
                                systemId = sys.id,
                                displayName = sys.displayName,
                                folderName = match.name,
                                emoji = sys.emoji,
                                uri = Uri.fromFile(match)
                            )
                        )
                    }
                }
                return results
            }

            val children = SafFastHelper.listChildren(context, rootUri).filter { it.isDirectory }
            if (children.isEmpty()) return emptyList()
            for (sys in RetroSystemRegistry.systems) {
                val aliases = getAliasesForSystem(sys.id)
                val match = children.firstOrNull { child ->
                    aliases.any { it.equals(child.name, ignoreCase = true) }
                } ?: children.firstOrNull { child ->
                    matchesSystemFolderName(child.name, sys.id)
                } ?: run {
                    val parentSys = when (normalizeSystemId(sys.id)) {
                        "megadrive_msu" -> "genesis"
                        "pcenginecd" -> "pce"
                        else -> null
                    }
                    if (parentSys != null) {
                        val parentChild = children.firstOrNull { matchesSystemFolderName(it.name, parentSys) }
                        if (parentChild != null) {
                            SafFastHelper.listChildren(context, parentChild.uri).firstOrNull { sub ->
                                sub.isDirectory && isNestedSubfolderNameForSystem(sub.name, sys.id)
                            }
                        } else null
                    } else null
                }
                if (match != null) {
                    results.add(
                        DetectedSystemSummary(
                            systemId = sys.id,
                            displayName = sys.displayName,
                            folderName = match.name.ifBlank { sys.id },
                            emoji = sys.emoji,
                            uri = match.uri
                        )
                    )
                }
            }
            results
        } catch (e: Exception) {
            Log.e("SystemPathResolver", "Error inspeccionando sistemas en $rootUri: ${e.message}")
            emptyList()
        }
    }

    /**
     * Inspecciona múltiples carpetas raíz (principal y secundaria opcional) y combina los sistemas detectados sin duplicados.
     */
    fun inspectDetectedSystems(context: Context, rootUris: List<Uri?>): List<DetectedSystemSummary> {
        val merged = linkedMapOf<String, DetectedSystemSummary>()
        for (uri in rootUris) {
            if (uri == null) continue
            for (summary in inspectDetectedSystems(context, uri)) {
                val key = normalizeSystemId(summary.systemId)
                if (!merged.containsKey(key)) {
                    merged[key] = summary
                }
            }
        }
        return merged.values.toList()
    }

    /**
     * Busca si existe una carpeta de BIOS o system dentro de la raíz seleccionada (ej. bios/, system/, firmware/).
     */
    fun findBiosFolder(context: Context, rootUri: Uri): Uri? {
        return try {
            val children = SafFastHelper.listChildren(context, rootUri).filter { it.isDirectory }
            val biosAliases = listOf("bios", "bioses", "system", "firmware", "BIOS", "SYSTEM", "FIRMWARE")
            val match = children.firstOrNull { child ->
                biosAliases.any { it.equals(child.name, ignoreCase = true) }
            }
            match?.uri
        } catch (e: Exception) {
            Log.e("SystemPathResolver", "Error buscando carpeta bios en $rootUri: ${e.message}")
            null
        }
    }

    /**
     * Devuelve el nombre comercial en mayúsculas de cualquier identificador de sistema,
     * admitiendo tanto nombres de carpetas (megadrive, mastersystem, sega32x, etc.) como siglas (MD, SMS, GBC...).
     */
    fun getSystemDisplayName(systemTag: String?): String {
        val tag = systemTag?.lowercase()?.trim() ?: return "GAME BOY"
        return when {
            tag in listOf("32x", "sega32x", "sega 32x") -> "SEGA 32X"
            tag in listOf("md", "genesis", "megadrive", "sega genesis", "sega mega drive", "sega_genesis", "sega_megadrive") -> "MEGA DRIVE"
            tag in listOf("sms", "mastersystem", "sega master system", "sega_mastersystem") -> "MASTER SYSTEM"
            tag in listOf("sg1000", "sg-1000", "sega_sg1000", "segasg1000", "sega-sg1000", "sega sg-1000", "sc3000", "sc-3000") -> "SEGA SG-1000"
            tag in listOf("gg", "gamegear", "sega game gear", "game gear", "sega_game_gear") -> "GAME GEAR"
            isMdMsuIdentifier(tag) -> "MEGA DRIVE MSU"
            isSatellaviewIdentifier(tag) -> "SATELLAVIEW"
            isSufamiIdentifier(tag) -> "SUFAMI TURBO"
            isSnesMsu1Identifier(tag) || tag.contains("msu") -> "SNES MSU-1"
            tag in listOf("snes", "sfc", "super nintendo", "super_nintendo", "superfamicom") -> "SUPER NINTENDO"
            tag in listOf("gbc", "game boy color", "gameboycolor", "gbcolor") -> "GAME BOY COLOR"
            tag in listOf("gba", "game boy advance", "gameboyadvance", "agb") -> "GAME BOY ADVANCE"
            tag in listOf("gb", "game boy", "gameboy", "dmg") -> "GAME BOY"
            tag in listOf("nes", "fc", "famicom", "nintendones") -> "NES"
            isPceCdIdentifier(tag) -> "PC ENGINE CD"
            tag in listOf("pce", "pcengine", "tg16", "turbografx", "turbografx16") -> "PC ENGINE"
            tag in listOf("sgx", "supergrafx") -> "SUPERGRAFX"
            tag in listOf("ngp", "neogeopocket", "neo geo pocket") -> "NEO GEO POCKET"
            tag in listOf("ngpc", "neogeopocketcolor", "neo geo pocket color") -> "NEO GEO POCKET COLOR"
            tag in listOf("ws", "wswan", "wonderswan") -> "WONDERSWAN"
            tag in listOf("wsc", "wswanc", "wswan_color", "wonderswancolor", "wonderswan color") -> "WONDERSWAN COLOR"
            tag in listOf("atari2600", "a2600", "atari 2600", "atari") -> "ATARI 2600"
            tag in listOf("atari5200", "a5200", "atari 5200") -> "ATARI 5200"
            tag in listOf("atari7800", "a7800", "atari 7800") -> "ATARI 7800"
            tag in listOf("lynx", "atarilynx", "atari lynx") -> "ATARI LYNX"
            tag in listOf("cps1", "cps-1") -> "CPS1"
            tag in listOf("cps2", "cps-2") -> "CPS2"
            tag in listOf("cps3", "cps-3") -> "CPS3"
            tag in listOf("n64", "nintendo64", "nintendo 64") -> "NINTENDO 64"
            tag in listOf("psx", "playstation", "ps1", "sony playstation") -> "PLAYSTATION"
            tag in listOf("dreamcast", "dc", "sega dreamcast", "sega_dreamcast", "segadreamcast") -> "SEGA DREAMCAST"
            tag in listOf("saturn", "sega saturn", "sega_saturn", "segasaturn") -> "SEGA SATURN"
            tag in listOf("segacd", "scd", "megacd", "sega cd", "mega cd") -> "SEGA CD"
            tag in listOf("3ds", "n3ds", "nintendo3ds", "nintendo_3ds", "nintendo-3ds", "nintendo 3ds") -> "NINTENDO 3DS"
            tag in listOf("psp", "sonypsp", "sony_psp", "sony-psp", "sony psp", "playstationportable", "playstation_portable", "playstation portable") -> "SONY PSP"
            tag in listOf("nds", "ds", "nintendods", "nintendo_ds", "nintendo-ds", "nintendo ds") -> "NINTENDO DS"
            tag in listOf("neogeocd", "neocd", "neo_geo_cd", "neo-geo-cd", "neogeo_cd", "neogeo-cd", "neogeo cd", "neo geo cd", "snk_neogeocd", "snk-neogeocd", "snkneogeocd", "snk neo geo cd", "snk - neo geo cd", "ngcd", "neocdz") -> "NEOCD"
            tag in listOf("neogeo", "neo_geo", "neo-geo", "neo geo", "aes", "mvs", "snk_neogeo", "snk-neogeo", "snkneogeo", "snk neo geo", "snk - neo geo", "ng") -> "NEOGEO"
            tag in listOf("naomi2", "seganaomi2", "sega_naomi2", "sega-naomi2", "sega_naomi_2", "sega-naomi-2", "sega naomi 2", "naomi 2", "naomi_2", "naomi-2") -> "SEGA NAOMI 2"
            tag in listOf("naomi", "seganaomi", "sega_naomi", "sega-naomi", "sega naomi", "naomi1", "naomigd", "naomi_gd") -> "SEGA NAOMI"
            tag in listOf("atomiswave", "awave", "sammy_atomiswave", "sammy-atomiswave", "sammy atomiswave", "sammyatomiswave") -> "ATOMISWAVE"
            tag in listOf("triforce", "sega_triforce", "sega-triforce", "sega triforce", "seganamcotriforce", "namco_triforce", "gc_triforce") -> "SEGA TRIFORCE"
            tag in listOf("gchd", "gc_hd", "gc-hd", "gamecubehd", "gamecube_hd", "gamecube-hd", "gamecube hd", "nintendo gamecube hd", "nintendo_gamecube_hd") -> "GAMECUBE HD"
            tag in listOf("gc", "gamecube", "nintendo_gamecube", "nintendo-gamecube", "nintendogamecube", "nintendo gamecube") -> "GAMECUBE"
            tag in listOf("wii", "nintendo_wii", "nintendo-wii", "nintendowii", "nintendo wii") -> "NINTENDO WII"
            else -> tag.uppercase()
        }
    }

    /**
     * Color distintivo del sistema para insignias e indicadores visuales.
     */
    fun getSystemBadgeColor(systemTag: String?): androidx.compose.ui.graphics.Color {
        val tag = systemTag?.lowercase()?.trim() ?: return androidx.compose.ui.graphics.Color(0xFFA3BE8C)
        return when {
            tag in listOf("32x", "sega32x", "sega 32x") -> androidx.compose.ui.graphics.Color(0xFFE5A93C)
            isMdMsuIdentifier(tag) -> androidx.compose.ui.graphics.Color(0xFF38BDF8)
            tag in listOf("md", "genesis", "megadrive", "sega genesis", "sega mega drive", "sega_genesis", "sega_megadrive") -> androidx.compose.ui.graphics.Color(0xFFEBCB8B)
            isSatellaviewIdentifier(tag) -> androidx.compose.ui.graphics.Color(0xFF7C4DFF)
            isSufamiIdentifier(tag) -> androidx.compose.ui.graphics.Color(0xFFFF4081)
            isSnesMsu1Identifier(tag) -> androidx.compose.ui.graphics.Color(0xFF88C0D0)
            tag in listOf("sms", "mastersystem", "sega master system", "sega_mastersystem") -> androidx.compose.ui.graphics.Color(0xFFD08770)
            tag in listOf("sg1000", "sg-1000", "sega_sg1000", "segasg1000", "sega-sg1000", "sega sg-1000", "sc3000", "sc-3000") -> androidx.compose.ui.graphics.Color(0xFFE06C75)
            tag in listOf("gg", "gamegear", "sega game gear", "game gear", "sega_game_gear") -> androidx.compose.ui.graphics.Color(0xFF88C0D0)
            tag in listOf("snes", "sfc", "super nintendo", "super_nintendo", "superfamicom") -> androidx.compose.ui.graphics.Color(0xFF81A1C1)
            tag in listOf("gbc", "game boy color", "gameboycolor", "gbcolor") -> androidx.compose.ui.graphics.Color(0xFFB48EAD)
            tag in listOf("gba", "game boy advance", "gameboyadvance", "agb") -> androidx.compose.ui.graphics.Color(0xFF9575CD)
            tag in listOf("gb", "game boy", "gameboy", "dmg") -> androidx.compose.ui.graphics.Color(0xFFA3BE8C)
            tag in listOf("nes", "fc", "famicom", "nintendones") -> androidx.compose.ui.graphics.Color(0xFFE57373)
            isPceCdIdentifier(tag) -> androidx.compose.ui.graphics.Color(0xFFFF7043)
            tag in listOf("pce", "pcengine", "tg16", "turbografx", "turbografx16") -> androidx.compose.ui.graphics.Color(0xFFFF5722)
            tag in listOf("sgx", "supergrafx") -> androidx.compose.ui.graphics.Color(0xFF26A69A)
            tag in listOf("ngp", "neogeopocket", "neo geo pocket") -> androidx.compose.ui.graphics.Color(0xFF42A5F5)
            tag in listOf("ngpc", "neogeopocketcolor", "neo geo pocket color") -> androidx.compose.ui.graphics.Color(0xFF00E5FF)
            tag in listOf("ws", "wswan", "wonderswan") -> androidx.compose.ui.graphics.Color(0xFF9E9E9E)
            tag in listOf("wsc", "wswanc", "wswan_color", "wonderswancolor", "wonderswan color") -> androidx.compose.ui.graphics.Color(0xFF7C4DFF)
            tag in listOf("atari2600", "a2600", "atari 2600", "atari") -> androidx.compose.ui.graphics.Color(0xFFD08770)
            tag in listOf("atari5200", "a5200", "atari 5200") -> androidx.compose.ui.graphics.Color(0xFFEBCB8B)
            tag in listOf("atari7800", "a7800", "atari 7800") -> androidx.compose.ui.graphics.Color(0xFFBF616A)
            tag in listOf("lynx", "atarilynx", "atari lynx") -> androidx.compose.ui.graphics.Color(0xFFA3BE8C)
            tag in listOf("cps1", "cps-1") -> androidx.compose.ui.graphics.Color(0xFFE53935)
            tag in listOf("cps2", "cps-2") -> androidx.compose.ui.graphics.Color(0xFF1E88E5)
            tag in listOf("cps3", "cps-3") -> androidx.compose.ui.graphics.Color(0xFF8E24AA)
            tag in listOf("n64", "nintendo64", "nintendo 64") -> androidx.compose.ui.graphics.Color(0xFF2E7D32)
            tag in listOf("psx", "playstation", "ps1", "sony playstation") -> androidx.compose.ui.graphics.Color(0xFF003791)
            tag in listOf("dreamcast", "dc", "sega dreamcast", "sega_dreamcast", "segadreamcast") -> androidx.compose.ui.graphics.Color(0xFFFF6D00)
            tag in listOf("saturn", "sega saturn", "sega_saturn", "segasaturn") -> androidx.compose.ui.graphics.Color(0xFF5C6BC0)
            tag in listOf("segacd", "scd", "megacd", "sega cd", "mega cd") -> androidx.compose.ui.graphics.Color(0xFFFFD54F)
            tag in listOf("3ds", "n3ds", "nintendo3ds", "nintendo_3ds", "nintendo-3ds", "nintendo 3ds") -> androidx.compose.ui.graphics.Color(0xFFD32F2F)
            tag in listOf("psp", "sonypsp", "sony_psp", "sony-psp", "sony psp", "playstationportable", "playstation_portable", "playstation portable") -> androidx.compose.ui.graphics.Color(0xFF1565C0)
            tag in listOf("nds", "ds", "nintendods", "nintendo_ds", "nintendo-ds", "nintendo ds") -> androidx.compose.ui.graphics.Color(0xFF0288D1)
            tag in listOf("neogeocd", "neocd", "neo_geo_cd", "neo-geo-cd", "neogeo_cd", "neogeo-cd", "neogeo cd", "neo geo cd", "snk_neogeocd", "snk-neogeocd", "snkneogeocd", "snk neo geo cd", "snk - neo geo cd", "ngcd", "neocdz") -> androidx.compose.ui.graphics.Color(0xFFC2185B)
            tag in listOf("neogeo", "neo_geo", "neo-geo", "neo geo", "aes", "mvs", "snk_neogeo", "snk-neogeo", "snkneogeo", "snk neo geo", "snk - neo geo", "ng") -> androidx.compose.ui.graphics.Color(0xFFD32F2F)
            tag in listOf("naomi2", "seganaomi2", "sega_naomi2", "sega-naomi2", "sega_naomi_2", "sega-naomi-2", "sega naomi 2", "naomi 2", "naomi_2", "naomi-2") -> androidx.compose.ui.graphics.Color(0xFF00ACC1)
            tag in listOf("naomi", "seganaomi", "sega_naomi", "sega-naomi", "sega naomi", "naomi1", "naomigd", "naomi_gd") -> androidx.compose.ui.graphics.Color(0xFF00897B)
            tag in listOf("atomiswave", "awave", "sammy_atomiswave", "sammy-atomiswave", "sammy atomiswave", "sammyatomiswave") -> androidx.compose.ui.graphics.Color(0xFFFB8C00)
            tag in listOf("triforce", "sega_triforce", "sega-triforce", "sega triforce", "seganamcotriforce", "namco_triforce", "gc_triforce") -> androidx.compose.ui.graphics.Color(0xFF1E88E5)
            tag in listOf("gchd", "gc_hd", "gc-hd", "gamecubehd", "gamecube_hd", "gamecube-hd", "gamecube hd", "nintendo gamecube hd", "nintendo_gamecube_hd") -> androidx.compose.ui.graphics.Color(0xFF8E24AA)
            tag in listOf("gc", "gamecube", "nintendo_gamecube", "nintendo-gamecube", "nintendogamecube", "nintendo gamecube") -> androidx.compose.ui.graphics.Color(0xFF6A1B9A)
            tag in listOf("wii", "nintendo_wii", "nintendo-wii", "nintendowii", "nintendo wii") -> androidx.compose.ui.graphics.Color(0xFF0097A7)
            else -> androidx.compose.ui.graphics.Color(0xFFA3BE8C)
        }
    }
}
