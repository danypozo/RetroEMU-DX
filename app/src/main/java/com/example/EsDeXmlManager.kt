package com.example

import android.content.Context
import android.net.Uri
import android.util.Log
import android.util.Xml
import org.xmlpull.v1.XmlPullParser
import java.io.File
import java.io.InputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class EsDeGameEntry(
    val path: String = "",
    val name: String = "",
    val desc: String = "",
    val rating: String = "",
    val releaseDate: String = "",
    val developer: String = "",
    val publisher: String = "",
    val genre: String = "",
    val players: String = "",
    val image: String = "",
    val marquee: String = "",
    val video: String = "",
    val thumbnail: String = ""
)

data class EsDeXmlImportResult(
    val totalGamesParsed: Int = 0,
    val totalInjected: Int = 0,
    val mediaFilesCopied: Int = 0,
    val systemTagsInjected: List<String> = emptyList(),
    val errorMessage: String? = null
)

object EsDeXmlManager {

    /**
     * Parses an ES-DE XML stream (e.g. gamelist.xml or custom ES-DE metadata XML).
     */
    fun parseGamelistXml(inputStream: InputStream): List<EsDeGameEntry> {
        val games = mutableListOf<EsDeGameEntry>()
        try {
            val parser = Xml.newPullParser()
            parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
            parser.setInput(inputStream, "UTF-8")

            var eventType = parser.eventType
            var currentTag: String? = null

            var path = ""
            var name = ""
            var desc = ""
            var rating = ""
            var releaseDate = ""
            var developer = ""
            var publisher = ""
            var genre = ""
            var players = ""
            var image = ""
            var marquee = ""
            var video = ""
            var thumbnail = ""

            while (eventType != XmlPullParser.END_DOCUMENT) {
                when (eventType) {
                    XmlPullParser.START_TAG -> {
                        currentTag = parser.name?.lowercase()
                        if (currentTag == "game") {
                            path = ""
                            name = ""
                            desc = ""
                            rating = ""
                            releaseDate = ""
                            developer = ""
                            publisher = ""
                            genre = ""
                            players = ""
                            image = ""
                            marquee = ""
                            video = ""
                            thumbnail = ""
                        }
                    }
                    XmlPullParser.TEXT -> {
                        val text = parser.text?.trim() ?: ""
                        if (text.isNotEmpty() && currentTag != null) {
                            when (currentTag) {
                                "path" -> path += if (path.isEmpty()) text else " $text"
                                "name" -> name += if (name.isEmpty()) text else " $text"
                                "desc" -> desc += if (desc.isEmpty()) text else " $text"
                                "rating" -> rating += text
                                "releasedate" -> releaseDate += text
                                "developer" -> developer += if (developer.isEmpty()) text else " $text"
                                "publisher" -> publisher += if (publisher.isEmpty()) text else " $text"
                                "genre" -> genre += if (genre.isEmpty()) text else " $text"
                                "players" -> players += text
                                "image" -> image += text
                                "marquee", "wheel" -> marquee += text
                                "video" -> video += text
                                "thumbnail" -> thumbnail += text
                            }
                        }
                    }
                    XmlPullParser.END_TAG -> {
                        val tag = parser.name?.lowercase()
                        if (tag == "game") {
                            games.add(
                                EsDeGameEntry(
                                    path = path,
                                    name = name,
                                    desc = desc,
                                    rating = rating,
                                    releaseDate = releaseDate,
                                    developer = developer,
                                    publisher = publisher,
                                    genre = genre,
                                    players = players,
                                    image = image,
                                    marquee = marquee,
                                    video = video,
                                    thumbnail = thumbnail
                                )
                            )
                        }
                        currentTag = null
                    }
                }
                eventType = parser.next()
            }
        } catch (e: Exception) {
            Log.e("EsDeXmlManager", "Error parsing gamelist XML: ${e.message}", e)
        }
        return games
    }

    /**
     * Injects parsed ES-DE XML metadata and text into application system folders (`text/<system>/` or system ROM folders).
     * @param context Application context
     * @param xmlUri URI of the XML file selected by the user
     * @param selectedSystemTag Target system tag ("ALL" for auto-detect or all, or specific tag like "snes", "gba", "sega32x", "nes", etc.)
     */
    suspend fun injectEsDeXmlData(
        context: Context,
        xmlUri: Uri,
        selectedSystemTag: String = "ALL"
    ): EsDeXmlImportResult = withContext(Dispatchers.IO) {
        var totalParsed = 0
        var totalInjected = 0
        var mediaCopied = 0
        val affectedSystems = mutableSetOf<String>()

        try {
            val inputStream = context.contentResolver.openInputStream(xmlUri)
                ?: return@withContext EsDeXmlImportResult(errorMessage = "No se pudo abrir el archivo XML seleccionado.")

            val entries = inputStream.use { parseGamelistXml(it) }
            totalParsed = entries.size

            if (entries.isEmpty()) {
                return@withContext EsDeXmlImportResult(
                    totalGamesParsed = 0,
                    errorMessage = "El archivo XML seleccionado no contiene entradas válidas de juegos (<game>)."
                )
            }

            val baseDir = context.getExternalFilesDir(null) ?: context.filesDir

            for (entry in entries) {
                // Infer base ROM filename from path or name
                val romFileName = when {
                    entry.path.isNotBlank() -> File(entry.path).name
                    entry.name.isNotBlank() -> "${entry.name}.rom"
                    else -> continue
                }
                val baseStem = romFileName.substringBeforeLast('.').trim()
                if (baseStem.isBlank()) continue

                // Determine target system tag
                val sysTag = if (selectedSystemTag != "ALL") {
                    selectedSystemTag.lowercase()
                } else {
                    detectSystemFromEntry(entry, romFileName)
                }

                affectedSystems.add(sysTag)

                // Target directory structure for system metadata (text/<system>)
                val textDir = File(baseDir, "text/$sysTag").apply { if (!exists()) mkdirs() }

                // 2. Write formatted description / metadata text
                val txtFile = File(textDir, "$baseStem.txt")
                val textBuilder = StringBuilder()
                if (entry.name.isNotBlank()) textBuilder.append("Título: ${entry.name}\n")
                if (entry.developer.isNotBlank()) textBuilder.append("Desarrollador: ${entry.developer}\n")
                if (entry.publisher.isNotBlank()) textBuilder.append("Editor: ${entry.publisher}\n")
                if (entry.genre.isNotBlank()) textBuilder.append("Género: ${entry.genre}\n")
                if (entry.releaseDate.isNotBlank()) textBuilder.append("Año: ${entry.releaseDate.take(4)}\n")
                if (entry.rating.isNotBlank()) {
                    val stars = (entry.rating.toFloatOrNull() ?: 0f) * 5f
                    textBuilder.append("Valoración: ${String.format("%.1f", stars)}/5 ★\n")
                }
                if (entry.desc.isNotBlank()) {
                    textBuilder.append("\n${entry.desc}\n")
                }

                if (textBuilder.isNotBlank()) {
                    txtFile.writeText(textBuilder.toString(), Charsets.UTF_8)
                }

                // 3. Write JSON metadata file for structured queries
                val jsonFile = File(textDir, "$baseStem.json")
                val jsonObj = org.json.JSONObject().apply {
                    put("name", entry.name)
                    put("desc", entry.desc)
                    put("developer", entry.developer)
                    put("publisher", entry.publisher)
                    put("genre", entry.genre)
                    put("releaseDate", entry.releaseDate)
                    put("rating", entry.rating)
                    put("system", sysTag)
                    put("image", entry.image)
                    put("marquee", entry.marquee)
                    put("video", entry.video)
                }
                jsonFile.writeText(jsonObj.toString(2), Charsets.UTF_8)

                totalInjected++
            }

            BoxartManager.clearLocalMediaCaches()

            EsDeXmlImportResult(
                totalGamesParsed = totalParsed,
                totalInjected = totalInjected,
                mediaFilesCopied = mediaCopied,
                systemTagsInjected = affectedSystems.toList()
            )
        } catch (e: Exception) {
            Log.e("EsDeXmlManager", "Error in injectEsDeXmlData: ${e.message}", e)
            EsDeXmlImportResult(
                totalGamesParsed = totalParsed,
                totalInjected = totalInjected,
                errorMessage = "Error al inyectar datos desde el XML de ES-DE: ${e.message}"
            )
        }
    }

    const val APP_PACKAGE_ID = "com.retroemudx.app"
    const val APP_MAIN_ACTIVITY = "com.retroemudx.app/com.example.MainActivity"
    const val APP_ALIAS_ACTIVITY = "com.retroemudx.app/.MainActivity"
    const val APP_FULL_ALIAS_ACTIVITY = "com.retroemudx.app/com.retroemudx.app.MainActivity"

    data class EsDeSystemConfig(
        val id: String,
        val title: String,
        val icon: String,
        val ext: String,
        val path: String,
        val systemTag: String,
        val emuName: String,
        val labelName: String,
        val platform: String = id,
        val theme: String = id,
        val aliases: List<String> = listOf(id)
    )

    val allSystemConfigs: List<EsDeSystemConfig> = listOf(
        EsDeSystemConfig("nes", "Nintendo NES", "🔴", ".nes .NES .fds .FDS .zip .ZIP .7z .7Z", "%ROMPATH%/nes", "NES", "NES", "NES (Standalone)", "nes", "nes", listOf("nes", "famicom", "fds", "nes aladdin", "nes_aladdin", "neshd", "nintendo", "nintendones")),
        EsDeSystemConfig("gba", "Game Boy Advance", "🟣", ".gba .GBA .zip .ZIP .7z .7Z", "%ROMPATH%/gba", "GBA", "GBA", "GBA (Standalone)", "gba", "gba", listOf("gba", "gameboyadvance", "game boy advance", "game_boy_advance", "agb")),
        EsDeSystemConfig("sega32x", "Sega 32X", "🌟", ".32x .32X .bin .BIN .zip .ZIP .7z .7Z", "%ROMPATH%/sega32x", "32X", "32X", "Sega 32X (Standalone)", "sega32x", "sega32x", listOf("sega32x", "sega32xjp", "sega32xna", "32x", "sega 32x", "sega_32x", "sega-32x", "mega32x")),
        EsDeSystemConfig("segacd", "Sega CD / Mega CD", "💿", ".chd .CHD .cue .CUE .iso .ISO .bin .BIN .m3u .M3U .zip .ZIP .7z .7Z", "%ROMPATH%/segacd", "SEGACD", "SEGACD", "Sega CD (Genesis Plus GX)", "segacd", "segacd", listOf("segacd", "megacd", "megacdjp", "sega cd", "mega cd", "sega_cd", "mega_cd", "sega-cd", "mega-cd", "scd", "mcd")),
        EsDeSystemConfig("gb", "Game Boy", "🎮", ".gb .GB .zip .ZIP .7z .7Z", "%ROMPATH%/gb", "GB", "GB", "Game Boy (Standalone)", "gb", "gb", listOf("gb", "sgb", "gameboy", "game boy", "game_boy")),
        EsDeSystemConfig("gbc", "Game Boy Color", "🌈", ".gbc .GBC .zip .ZIP .7z .7Z", "%ROMPATH%/gbc", "GBC", "GBC", "Game Boy Color (Standalone)", "gbc", "gbc", listOf("gbc", "gbc2players", "gameboycolor", "game boy color", "game_boy_color")),
        EsDeSystemConfig("snes", "Super Nintendo", "🕹️", ".sfc .SFC .smc .SMC .fig .FIG .swc .SWC .zip .ZIP .7z .7Z", "%ROMPATH%/snes", "SNES", "SNES", "SNES (Standalone)", "snes", "snes", listOf("snes", "sfc", "snesna", "supernintendo", "super nintendo", "super_nintendo", "superfamicom", "super famicom")),
        EsDeSystemConfig("snes_msu1", "SNES MSU-1", "📀", ".msu .MSU .pcm .PCM .sfc .SFC .smc .SMC .fig .FIG .swc .SWC .zip .ZIP .7z .7Z", "%ROMPATH%/snesmsu", "SNES_MSU1", "MSU1", "SNES MSU-1 (Standalone)", "snes", "snesmsu", listOf("snes msu", "snes_msu1", "snesmsu1", "msu1", "snes_msu", "snes-msu", "snesmsu", "snes msu1", "snes-msu1", "snes msu-1", "snes_msu-1", "msu-1", "msu", "snes msu 1", "supernintendomsu1")),
        EsDeSystemConfig("satellaview", "Nintendo Satellaview", "📡", ".bs .BS .sfc .SFC .smc .SMC .zip .ZIP .7z .7Z", "%ROMPATH%/satellaview", "SATELLAVIEW", "SATELLAVIEW", "Satellaview (Snes9x)", "satellaview", "satellaview", listOf("satellaview", "bsx", "bs-x", "bs_x", "nintendo satellaview", "nintendo_satellaview")),
        EsDeSystemConfig("sufami", "Sufami Turbo", "🧩", ".st .ST .sfc .SFC .smc .SMC .zip .ZIP .7z .7Z", "%ROMPATH%/sufami", "SUFAMI", "SUFAMI", "Sufami Turbo (Snes9x)", "sufami", "sufami", listOf("sufami", "sufamiturbo", "sufami_turbo", "sufami-turbo", "sufami turbo", "bandai sufami turbo")),
        EsDeSystemConfig("megadrive", "Sega Genesis / Mega Drive", "⚡", ".md .MD .gen .GEN .smd .SMD .bin .BIN .zip .ZIP .7z .7Z", "%ROMPATH%/megadrive", "MEGADRIVE", "MEGADRIVE", "Genesis (Standalone)", "megadrive", "megadrive", listOf("megadrive", "genesis", "megadrivejp", "nomad", "mega drive", "mega_drive", "mega-drive", "sega megadrive", "sega genesis", "md")),
        EsDeSystemConfig("megadrive_msu", "Mega Drive MSU", "💿", ".md .MD .gen .GEN .smd .SMD .bin .BIN .cue .CUE .chd .CHD .iso .ISO .zip .ZIP .7z .7Z", "%ROMPATH%/megadrive_msu", "MEGADRIVE_MSU", "MD_MSU", "Mega Drive MSU (Genesis Plus GX)", "megadrive", "megadrive_msu", listOf("megadrive_msu", "megadrive-msu", "megadrivemsu", "megadrive msu", "md_msu", "md-msu", "mdmsu", "msu-md", "msumd", "msu_md", "genesis_msu", "genesis-msu", "genesis msu", "genesismsu", "mdplus", "md+")),
        EsDeSystemConfig("sg1000", "Sega SG-1000", "🕹️", ".sg .SG .sc .SC .sf7 .SF7 .bin .BIN .rom .ROM .zip .ZIP .7z .7Z", "%ROMPATH%/sg-1000", "SG1000", "SG1000", "Sega SG-1000 (Gearsystem)", "sg-1000", "sg-1000", listOf("sg-1000", "sg1000", "multivision", "sg_1000", "sg 1000", "sega sg1000", "sega sg-1000", "sc3000", "sc-3000")),
        EsDeSystemConfig("mastersystem", "Sega Master System", "📺", ".sms .SMS .bin .BIN .zip .ZIP .7z .7Z", "%ROMPATH%/mastersystem", "MASTERSYSTEM", "MASTERSYSTEM", "Master System (Standalone)", "mastersystem", "mastersystem", listOf("mastersystem", "mark3", "sms", "master system", "master_system", "master-system", "sega master system")),
        EsDeSystemConfig("gamegear", "Sega Game Gear", "👾", ".gg .GG .bin .BIN .zip .ZIP .7z .7Z", "%ROMPATH%/gamegear", "GAMEGEAR", "GEAR", "Gear (Standalone)", "gamegear", "gamegear", listOf("gamegear", "gg", "game gear", "game_gear", "game-gear", "sega game gear")),
        EsDeSystemConfig("pce", "PC Engine / TG16", "📟", ".pce .PCE .chd .CHD .cue .CUE .ccd .CCD .iso .ISO .zip .ZIP .7z .7Z", "%ROMPATH%/pcengine", "PCE", "PCE", "PC Engine (Standalone)", "pcengine", "pcengine", listOf("pcengine", "tg16", "pce", "turbografx16", "turbografx", "turbografx-16", "pc engine", "pc_engine", "pc-engine")),
        EsDeSystemConfig("pcenginecd", "PC Engine CD / TurboGrafx-CD", "💿", ".chd .CHD .cue .CUE .ccd .CCD .iso .ISO .bin .BIN .m3u .M3U .zip .ZIP .7z .7Z", "%ROMPATH%/pcenginecd", "PCECD", "PCECD", "PC Engine CD (Beetle PCE Fast)", "pcenginecd", "pcenginecd", listOf("pcenginecd", "pcecd", "pce-cd", "pce_cd", "pcengine-cd", "pcengine_cd", "pc engine cd", "tg-cd", "tgcd", "tg_cd", "tg16cd", "turbografxcd", "turbografx-cd", "turbografx cd")),
        EsDeSystemConfig("supergrafx", "PC Engine SuperGrafx", "🧬", ".sgx .SGX .pce .PCE .zip .ZIP .7z .7Z", "%ROMPATH%/supergrafx", "SGX", "SUPERGRAFX", "SuperGrafx (Standalone)", "supergrafx", "supergrafx", listOf("supergrafx", "sgx", "super grafx", "super_grafx", "pce_supergrafx")),
        EsDeSystemConfig("ngp", "Neo Geo Pocket", "💎", ".ngp .NGP .zip .ZIP .7z .7Z", "%ROMPATH%/ngp", "NGP", "NGP", "NGP (Standalone)", "ngp", "ngp", listOf("ngp", "neogeopocket", "neo geo pocket", "neo_geo_pocket")),
        EsDeSystemConfig("ngpc", "Neo Geo Pocket Color", "🎨", ".ngc .NGC .ngpc .NGPC .zip .ZIP .7z .7Z", "%ROMPATH%/ngpc", "NGPC", "NGPC", "NGPC (Standalone)", "ngpc", "ngpc", listOf("ngpc", "neogeopocketcolor", "neo geo pocket color", "neo_geo_pocket_color", "ngc")),
        EsDeSystemConfig("wonderswan", "WonderSwan", "🐧", ".ws .WS .zip .ZIP .7z .7Z", "%ROMPATH%/wonderswan", "WS", "WONDERSWAN", "WonderSwan (Standalone)", "wonderswan", "wonderswan", listOf("wonderswan", "ws", "wswan", "wonder swan", "wonder_swan")),
        EsDeSystemConfig("wonderswancolor", "WonderSwan Color", "💫", ".wsc .WSC .zip .ZIP .7z .7Z", "%ROMPATH%/wonderswancolor", "WSC", "WONDERSWANCOLOR", "WonderSwan Color (Standalone)", "wonderswancolor", "wonderswancolor", listOf("wonderswancolor", "wsc", "wswanc", "wonder swan color", "wonderswan color", "wonder_swan_color")),
        EsDeSystemConfig("atari2600", "Atari 2600", "🕹️", ".a26 .A26 .bin .BIN .zip .ZIP .7z .7Z", "%ROMPATH%/atari2600", "ATARI2600", "ATARI2600", "Atari 2600 (Stella)", "atari2600", "atari2600", listOf("atari2600", "a2600", "atari 2600", "atari_2600", "atari-2600")),
        EsDeSystemConfig("atari5200", "Atari 5200", "🕹️", ".a52 .A52 .bin .BIN .zip .ZIP .7z .7Z", "%ROMPATH%/atari5200", "ATARI5200", "ATARI5200", "Atari 5200 (Atari800)", "atari5200", "atari5200", listOf("atari5200", "a5200", "atari 5200", "atari_5200", "atari-5200")),
        EsDeSystemConfig("atari7800", "Atari 7800", "🕹️", ".a78 .A78 .bin .BIN .zip .ZIP .7z .7Z", "%ROMPATH%/atari7800", "ATARI7800", "ATARI7800", "Atari 7800 (ProSystem)", "atari7800", "atari7800", listOf("atari7800", "a7800", "atari 7800", "atari_7800", "atari-7800")),
        EsDeSystemConfig("atarilynx", "Atari Lynx", "🐱", ".lnx .LNX .zip .ZIP .7z .7Z", "%ROMPATH%/atarilynx", "ATARILYNX", "ATARILYNX", "Atari Lynx (Handy/Beetle)", "atarilynx", "atarilynx", listOf("atarilynx", "lynx", "atari lynx", "atari_lynx", "atari-lynx")),
        EsDeSystemConfig("cps1", "Capcom CPS1", "🕹️", ".zip .ZIP .7z .7Z", "%ROMPATH%/cps1", "CPS1", "CPS1", "Capcom CPS1 (FinalBurn Neo)", "arcade", "cps1", listOf("cps1", "cps", "cps-1", "cps 1", "cps_1", "capcom1", "capcom cps1")),
        EsDeSystemConfig("cps2", "Capcom CPS2", "🎮", ".zip .ZIP .7z .7Z", "%ROMPATH%/cps2", "CPS2", "CPS2", "Capcom CPS2 (FinalBurn Neo)", "arcade", "cps2", listOf("cps2", "cps-2", "cps 2", "cps_2", "capcom2", "capcom cps2")),
        EsDeSystemConfig("cps3", "Capcom CPS3", "💿", ".zip .ZIP .7z .7Z", "%ROMPATH%/cps3", "CPS3", "CPS3", "Capcom CPS3 (FinalBurn Neo)", "arcade", "cps3", listOf("cps3", "cps-3", "cps 3", "cps_3", "capcom3", "capcom cps3")),
        EsDeSystemConfig("n64", "Nintendo 64", "⛰️", ".n64 .N64 .z64 .Z64 .v64 .V64 .zip .ZIP .7z .7Z", "%ROMPATH%/n64", "N64", "N64", "Nintendo 64 (Mupen64Plus-Next)", "n64", "n64", listOf("n64", "n64dd", "aleck64", "nintendo64", "nintendo 64", "nintendo_64", "nintendo-64")),
        EsDeSystemConfig("psx", "Sony PlayStation", "🔷", ".chd .CHD .pbp .PBP .cue .CUE .ccd .CCD .iso .ISO .bin .BIN .img .IMG .m3u .M3U", "%ROMPATH%/psx", "PSX", "PSX", "PlayStation (PCSX-ReARMed)", "psx", "psx", listOf("psx", "ps1", "playstation", "psone", "sony playstation", "sony_playstation")),
        EsDeSystemConfig("saturn", "Sega Saturn", "🪐", ".chd .CHD .cue .CUE .ccd .CCD .iso .ISO .bin .BIN .m3u .M3U", "%ROMPATH%/saturn", "SATURN", "SATURN", "Sega Saturn (YabaSanshiro)", "saturn", "saturn", listOf("saturn", "saturnjp", "segasaturn", "sega saturn", "sega_saturn", "sega-saturn", "ss")),
        EsDeSystemConfig("dreamcast", "Sega Dreamcast", "🌀", ".chd .CHD .cdi .CDI .gdi .GDI .cue .CUE .m3u .M3U", "%ROMPATH%/dreamcast", "DREAMCAST", "DREAMCAST", "Sega Dreamcast (Flycast)", "dreamcast", "dreamcast", listOf("dreamcast", "dc", "segadreamcast", "sega dreamcast", "sega_dreamcast", "sega-dreamcast")),
        EsDeSystemConfig("nds", "Nintendo DS", "📱", ".nds .NDS .dsi .DSI .ids .IDS .zip .ZIP .7z .7Z", "%ROMPATH%/nds", "NDS", "NDS", "Nintendo DS (melonDS)", "nds", "nds", listOf("nds", "ds", "nintendods", "nintendo ds", "nintendo_ds", "nintendo-ds")),
        EsDeSystemConfig("n3ds", "Nintendo 3DS", "🕹️", ".3ds .3DS .cia .CIA .cxi .CXI .cci .CCI .3dsx .3DSX .app .APP .axf .AXF .zip .ZIP .7z .7Z", "%ROMPATH%/n3ds", "3DS", "3DS", "Nintendo 3DS (Citra)", "n3ds", "n3ds", listOf("n3ds", "3ds", "nintendo3ds", "nintendo 3ds", "nintendo_3ds", "nintendo-3ds")),
        EsDeSystemConfig("neogeo", "SNK Neo Geo", "🕹️", ".zip .ZIP .7z .7Z", "%ROMPATH%/neogeo", "NEOGEO", "NEOGEO", "SNK Neo Geo (FinalBurn Neo)", "neogeo", "neogeo", listOf("neogeo", "neogeomvs", "neo-geo", "neo_geo", "neo geo", "mvs", "aes", "snk neogeo", "snk neo geo")),
        EsDeSystemConfig("neogeocd", "SNK Neo Geo CD", "💿", ".chd .CHD .cue .CUE .ccd .CCD .iso .ISO .bin .BIN .m3u .M3U .zip .ZIP .7z .7Z", "%ROMPATH%/neogeocd", "NEOGEOCD", "NEOGEOCD", "SNK Neo Geo CD (NeoCD)", "neogeocd", "neogeocd", listOf("neogeocd", "neogeocdjp", "neocd", "neo-geo-cd", "neo_geo_cd", "neo geo cd", "neogeo cd", "neogeo_cd", "neogeo-cd", "ngcd", "neocdz")),
        EsDeSystemConfig("naomi", "Sega NAOMI", "🕹️", ".zip .ZIP .7z .7Z .lst .LST .bin .BIN .dat .DAT .chd .CHD", "%ROMPATH%/naomi", "NAOMI", "NAOMI", "Sega NAOMI (Flycast)", "arcade", "naomi", listOf("naomi", "naomigd", "seganaomi", "sega naomi", "sega_naomi", "sega-naomi", "naomi1")),
        EsDeSystemConfig("naomi2", "Sega NAOMI 2", "🕹️", ".zip .ZIP .7z .7Z .lst .LST .bin .BIN .dat .DAT .chd .CHD", "%ROMPATH%/naomi2", "NAOMI2", "NAOMI2", "Sega NAOMI 2 (Flycast)", "arcade", "naomi2", listOf("naomi2", "naomi 2", "naomi_2", "naomi-2", "seganaomi2", "sega naomi 2", "sega_naomi_2")),
        EsDeSystemConfig("atomiswave", "Sammy Atomiswave", "🕹️", ".zip .ZIP .7z .7Z .lst .LST .bin .BIN .dat .DAT .chd .CHD", "%ROMPATH%/atomiswave", "ATOMISWAVE", "ATOMISWAVE", "Sammy Atomiswave (Flycast)", "arcade", "atomiswave", listOf("atomiswave", "awave", "sammy atomiswave", "sammy_atomiswave", "sammy-atomiswave")),
        EsDeSystemConfig("gc", "Nintendo GameCube", "🧊", ".rvz .RVZ .iso .ISO .gcz .GCZ .ciso .CISO .gcm .GCM .dol .DOL .m3u .M3U", "%ROMPATH%/gc", "GC", "GC", "Nintendo GameCube (Dolphin)", "gc", "gc", listOf("gc", "gamecube", "nintendogamecube", "nintendo gamecube", "nintendo_gamecube")),
        EsDeSystemConfig("gchd", "Nintendo GameCube HD", "✨", ".zip .ZIP .7z .7Z .gchd .GCHD", "%ROMPATH%/gchd", "GCHD", "GCHD", "Nintendo GameCube HD (Dolphin)", "gc", "gchd", listOf("gchd", "gamecubehd", "gc_hd", "gc-hd", "gc hd", "gamecube hd", "gamecube_hd", "gamecube-hd", "nintendo gamecube hd")),
        EsDeSystemConfig("triforce", "Sega Triforce", "🔱", ".iso .ISO .rvz .RVZ .gcz .GCZ .ciso .CISO .gcm .GCM .dol .DOL .elf .ELF .wia .WIA .m3u .M3U .zip .ZIP .7z .7Z", "%ROMPATH%/triforce", "TRIFORCE", "TRIFORCE", "Sega Triforce (Dolphin)", "arcade", "triforce", listOf("triforce", "sega triforce", "sega_triforce", "sega-triforce", "namco triforce")),
        EsDeSystemConfig("wii", "Nintendo Wii", "🎮", ".rvz .RVZ .wbfs .WBFS .iso .ISO .gcz .GCZ .ciso .CISO .wia .WIA .wad .WAD .m3u .M3U", "%ROMPATH%/wii", "WII", "WII", "Nintendo Wii (Dolphin)", "wii", "wii", listOf("wii", "wiiware", "nintendowii", "nintendo wii", "nintendo_wii", "nintendo-wii")),
        EsDeSystemConfig("psp", "Sony PSP", "🎮", ".iso .ISO .cso .CSO .pbp .PBP .chd .CHD .elf .ELF .prx .PRX .zip .ZIP .7z .7Z", "%ROMPATH%/psp", "PSP", "PSP", "Sony PSP (PPSSPP)", "psp", "psp", listOf("psp", "pspminis", "playstationportable", "playstation portable", "playstation_portable", "sony psp", "sony_psp"))
    )

    private fun normalizeEsSysName(raw: String): String =
        raw.trim().lowercase(java.util.Locale.ROOT).replace(Regex("[\\s_\\-]+"), "")

    fun resolveSafFileName(context: Context, uri: Uri): String {
        try {
            context.contentResolver.query(
                uri,
                arrayOf(android.provider.OpenableColumns.DISPLAY_NAME),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) {
                        val name = cursor.getString(idx)?.trim()
                        if (!name.isNullOrBlank()) return name
                    }
                }
            }
        } catch (_: Exception) {}
        val decoded = Uri.decode(uri.toString())
        return decoded.substringAfterLast('/').substringAfterLast(':').substringBefore('?').trim()
    }

    fun buildDefaultFindRulesXml(): String {
        return """<?xml version="1.0"?>
<ruleList>
    <emulator name="RETROEMU">
        <!-- RetroEMU Deluxe Multi-System Emulator ($APP_PACKAGE_ID) -->
        <rule type="androidpackage">
            <entry>$APP_MAIN_ACTIVITY</entry>
            <entry>$APP_FULL_ALIAS_ACTIVITY</entry>
            <entry>$APP_ALIAS_ACTIVITY</entry>
        </rule>
    </emulator>
</ruleList>"""
    }

    fun buildCommandLineForSystem(sys: EsDeSystemConfig): String {
        return """<command label="RetroEMU (Inyectado)">%EMULATOR_RETROEMU% %EXTRA_package%=$APP_PACKAGE_ID %EXTRA_systemTag%=${sys.systemTag} %EXTRA_injected_source%=InjectedXML %ACTIVITY_CLEAR_TASK% %ACTIVITY_CLEAR_TOP% %ACTION%=android.intent.action.VIEW %DATA%=%ROMSAF%</command>"""
    }

    fun buildSystemXmlSnippet(sys: EsDeSystemConfig): String {
        val cmd = buildCommandLineForSystem(sys)
        val canonicalName = when (sys.id) {
            "sg1000" -> "sg-1000"
            "pce" -> "pcengine"
            "snes_msu1" -> "snes msu"
            else -> sys.id
        }
        return """
	<system>
		<name>$canonicalName</name>
		<fullname>${sys.title}</fullname>
		<path>${sys.path}</path>
		<extension>${sys.ext}</extension>
		$cmd
		<platform>${sys.platform}</platform>
		<theme>${sys.theme}</theme>
	</system>
""".trimIndent()
    }

    private fun writeTextToSafUri(contentResolver: android.content.ContentResolver, fileUri: Uri, text: String): Boolean {
        val bytes = text.toByteArray(Charsets.UTF_8)
        try {
            contentResolver.openFileDescriptor(fileUri, "rwt")?.use { pfd ->
                java.io.FileOutputStream(pfd.fileDescriptor).use { fos ->
                    fos.channel.truncate(0)
                    fos.write(bytes)
                    fos.flush()
                }
                return true
            }
        } catch (_: Exception) {}
        try {
            contentResolver.openOutputStream(fileUri, "wt")?.use { out ->
                if (out is java.io.FileOutputStream) {
                    try { out.channel.truncate(0) } catch (_: Exception) {}
                }
                out.write(bytes)
                out.flush()
                return true
            }
        } catch (_: Exception) {}
        return try {
            contentResolver.openOutputStream(fileUri)?.use { out ->
                if (out is java.io.FileOutputStream) {
                    try { out.channel.truncate(0) } catch (_: Exception) {}
                }
                out.write(bytes)
                out.flush()
                true
            } ?: false
        } catch (_: Exception) {
            false
        }
    }

    fun mergeAllSystemsIntoSystemsXmlText(existingTextRaw: String): String {
        var currentText = existingTextRaw
        for (sys in allSystemConfigs) {
            val snippet = buildSystemXmlSnippet(sys)
            currentText = mergeSingleSystemIntoSystemsXmlText(currentText, sys.id, snippet)
        }
        return currentText
    }

    fun mergeRulesText(existingTextRaw: String, @Suppress("UNUSED_PARAMETER") rulesSnippetXml: String): String {
        val retroEmuBlock = """	<emulator name="RETROEMU">
		<!-- RetroEMU Deluxe Multi-System Emulator ($APP_PACKAGE_ID) -->
		<rule type="androidpackage">
			<entry>$APP_MAIN_ACTIVITY</entry>
			<entry>$APP_FULL_ALIAS_ACTIVITY</entry>
			<entry>$APP_ALIAS_ACTIVITY</entry>
		</rule>
	</emulator>"""

        if (existingTextRaw.isBlank()) {
            return "<?xml version=\"1.0\"?>\n<ruleList>\n$retroEmuBlock\n</ruleList>\n"
        }

        val existingRetroRuleRegex = Regex("(?si)[ \\t]*<emulator\\s+name=[\"']RETROEMU[\"']>.*?</emulator>")
        return if (existingRetroRuleRegex.containsMatchIn(existingTextRaw)) {
            existingRetroRuleRegex.replaceFirst(existingTextRaw, retroEmuBlock)
        } else {
            val closeTagRegex = Regex("(?i)[ \\t]*</ruleList\\s*>")
            val match = closeTagRegex.find(existingTextRaw)
            if (match != null) {
                existingTextRaw.substring(0, match.range.first) +
                    "$retroEmuBlock\n" +
                    existingTextRaw.substring(match.range.first)
            } else {
                existingTextRaw.trimEnd() + "\n$retroEmuBlock\n</ruleList>\n"
            }
        }
    }

    private fun mergeSingleSystemIntoSystemsXmlText(
        existingTextRaw: String,
        systemId: String,
        snippetXml: String
    ): String {
        if (existingTextRaw.isBlank()) {
            return "<?xml version=\"1.0\"?>\n<systemList>\n${snippetXml.trim()}\n</systemList>\n"
        }

        val config = allSystemConfigs.firstOrNull {
            it.id.equals(systemId, ignoreCase = true) ||
                normalizeEsSysName(it.id) == normalizeEsSysName(systemId) ||
                it.aliases.any { a -> a.equals(systemId, ignoreCase = true) || normalizeEsSysName(a) == normalizeEsSysName(systemId) }
        }

        val rawTargetNames = buildSet {
            add(systemId.trim().lowercase(java.util.Locale.ROOT))
            if (config != null) {
                add(config.id.trim().lowercase(java.util.Locale.ROOT))
                for (a in config.aliases) {
                    add(a.trim().lowercase(java.util.Locale.ROOT))
                }
            }
        }
        val normTargetNames = rawTargetNames.map { normalizeEsSysName(it) }.toSet()

        val commandLine = if (config != null) {
            buildCommandLineForSystem(config)
        } else {
            Regex("(?si)<command[^>]*>.*?</command>").find(snippetXml)?.value?.trim() ?: snippetXml.trim()
        }

        val anySystemBlockRegex = Regex("(?si)<system\\b[^>]*>.*?</system>")
        val nameTagRegex = Regex("(?si)<name>\\s*([^<]+?)\\s*</name>")

        // Surgically insert <command label="RetroEMU (Inyectado)"> into matching <system> blocks
        // without touching any other tags, platforms, extensions, or blocks in the original file.
        return anySystemBlockRegex.replace(existingTextRaw) { blockMatch ->
            val block = blockMatch.value
            val blockName = nameTagRegex.find(block)?.groupValues?.get(1)?.trim() ?: ""
            val blockNameLower = blockName.lowercase(java.util.Locale.ROOT)
            val blockNameNorm = normalizeEsSysName(blockName)

            val isMatch = blockName.isNotBlank() && (blockNameLower in rawTargetNames || blockNameNorm in normTargetNames)
            if (!isMatch) {
                block
            } else {
                val existingRetroCmdRegex = Regex("(?im)^([ \\t]*)<command[^>]*>(?:[^<]*%EMULATOR_RETROEMU%[^<]*)</command>")
                val existingRetroMatch = existingRetroCmdRegex.find(block)
                if (existingRetroMatch != null) {
                    val indent = existingRetroMatch.groupValues[1].ifEmpty { "\t\t" }
                    existingRetroCmdRegex.replaceFirst(block, "$indent$commandLine")
                } else {
                    val firstCmdRegex = Regex("(?im)^([ \\t]*)(<command\\b)")
                    val firstCmdMatch = firstCmdRegex.find(block)
                    if (firstCmdMatch != null) {
                        val indent = firstCmdMatch.groupValues[1].ifEmpty { "\t\t" }
                        block.substring(0, firstCmdMatch.range.first) +
                            "$indent$commandLine\n" +
                            block.substring(firstCmdMatch.range.first)
                    } else {
                        block
                    }
                }
            }
        }
    }

    /**
     * Injects or updates the RetroEMU <command> into a <system> block in an existing es_systems.xml file URI.
     * Verifies that the selected file is named 'es_systems.xml' before modifying it.
     */
    suspend fun injectSystemSnippetToXmlFile(
        context: Context,
        fileUri: Uri,
        systemId: String,
        snippetXml: String
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            val fileName = resolveSafFileName(context, fileUri)
            if (!fileName.equals("es_systems.xml", ignoreCase = true)) {
                return@withContext Result.failure(
                    Exception("Archivo incorrecto ('$fileName'). Para inyectar sistemas debes seleccionar exactamente el archivo 'es_systems.xml'.")
                )
            }

            val contentResolver = context.contentResolver
            val rawExistingText = contentResolver.openInputStream(fileUri)?.use {
                it.bufferedReader(Charsets.UTF_8).readText()
            } ?: ""

            val newText = mergeSingleSystemIntoSystemsXmlText(rawExistingText, systemId, snippetXml)

            if (!writeTextToSafUri(contentResolver, fileUri, newText)) {
                return@withContext Result.failure(Exception("No se pudo escribir en el archivo es_systems.xml seleccionado."))
            }

            Result.success("¡Sistema '$systemId' inyectado con éxito en es_systems.xml ($APP_PACKAGE_ID)!")
        } catch (e: Exception) {
            Log.e("EsDeXmlManager", "Error in injectSystemSnippetToXmlFile", e)
            Result.failure(e)
        }
    }

    /**
     * Injects or updates ALL systems into an existing es_systems.xml file URI in a single operation.
     * Verifies that the selected file is named 'es_systems.xml' before modifying it.
     */
    suspend fun injectAllSystemsToXmlFile(
        context: Context,
        fileUri: Uri
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            val fileName = resolveSafFileName(context, fileUri)
            if (!fileName.equals("es_systems.xml", ignoreCase = true)) {
                return@withContext Result.failure(
                    Exception("Archivo incorrecto ('$fileName'). Para inyectar los sistemas debes seleccionar exactamente el archivo 'es_systems.xml'.")
                )
            }

            val contentResolver = context.contentResolver
            val rawExistingText = contentResolver.openInputStream(fileUri)?.use {
                it.bufferedReader(Charsets.UTF_8).readText()
            } ?: ""

            val currentText = mergeAllSystemsIntoSystemsXmlText(rawExistingText)

            if (!writeTextToSafUri(contentResolver, fileUri, currentText)) {
                return@withContext Result.failure(Exception("No se pudo escribir en el archivo es_systems.xml seleccionado."))
            }

            Result.success("¡Los sistemas han sido inyectados correctamente en es_systems.xml!")
        } catch (e: Exception) {
            Log.e("EsDeXmlManager", "Error in injectAllSystemsToXmlFile", e)
            Result.failure(e)
        }
    }

    /**
     * Injects or updates the single RETROEMU emulator rule block into es_find_rules.xml file URI.
     * Verifies that the selected file is named 'es_find_rules.xml' before modifying it.
     */
    suspend fun injectRulesSnippetToXmlFile(
        context: Context,
        fileUri: Uri,
        rulesSnippetXml: String
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            val fileName = resolveSafFileName(context, fileUri)
            if (!fileName.equals("es_find_rules.xml", ignoreCase = true)) {
                return@withContext Result.failure(
                    Exception("Archivo incorrecto ('$fileName'). Para inyectar las reglas debes seleccionar exactamente el archivo 'es_find_rules.xml'.")
                )
            }

            val contentResolver = context.contentResolver
            val existingText = contentResolver.openInputStream(fileUri)?.use {
                it.bufferedReader(Charsets.UTF_8).readText()
            } ?: ""

            val updatedText = mergeRulesText(existingText, rulesSnippetXml)

            if (!writeTextToSafUri(contentResolver, fileUri, updatedText)) {
                return@withContext Result.failure(Exception("No se pudo escribir en el archivo es_find_rules.xml seleccionado."))
            }

            Result.success("¡Regla <emulator name=\"RETROEMU\"> inyectada con éxito en es_find_rules.xml!")
        } catch (e: Exception) {
            Log.e("EsDeXmlManager", "Error in injectRulesSnippetToXmlFile", e)
            Result.failure(e)
        }
    }

    fun detectSystemFromEntry(entry: EsDeGameEntry, romFileName: String): String {
        val pathLower = entry.path.lowercase()
        val imgLower = entry.image.lowercase()
        val ext = romFileName.substringAfterLast('.').lowercase()

        val folderResolved = SystemPathResolver.resolveFolderSystemFromPath(entry.path)
            ?: SystemPathResolver.resolveFolderSystemFromPath(entry.image)
            ?: SystemPathResolver.resolveFolderSystemFromPath(romFileName)

        if (folderResolved != null) {
            return when (folderResolved) {
                "DREAMCAST" -> "dreamcast"
                "PSX" -> "psx"
                "SATURN" -> "saturn"
                "MEGADRIVE_MSU" -> "megadrive_msu"
                "MD" -> "megadrive"
                "PCECD" -> "pcenginecd"
                "PCE" -> "pce"
                "32X" -> "sega32x"
                "SATELLAVIEW" -> "satellaview"
                "SUFAMI" -> "sufami"
                "SNES_MSU1" -> "snes_msu1"
                "SNES" -> "snes"
                "GBA" -> "gba"
                "GBC" -> "gbc"
                "GB" -> "gb"
                "NES" -> "nes"
                "SMS" -> "mastersystem"
                "GG" -> "gamegear"
                "SGX" -> "supergrafx"
                "NGPC" -> "ngpc"
                "NGP" -> "ngp"
                "WSC" -> "wswanc"
                "WS" -> "wswan"
                "N64" -> "n64"
                "ATARI2600" -> "atari2600"
                "ATARI5200" -> "atari5200"
                "ATARI7800" -> "atari7800"
                "LYNX" -> "atarilynx"
                "CPS1" -> "cps1"
                "CPS2" -> "cps2"
                "CPS3" -> "cps3"
                else -> folderResolved.lowercase()
            }
        }

        return when {
            pathLower.contains("dreamcast") || pathLower.contains("/dc/") || imgLower.contains("dreamcast") || ext in listOf("cdi", "gdi") -> "dreamcast"
            pathLower.contains("psx") || pathLower.contains("ps1") || pathLower.contains("playstation") || imgLower.contains("psx") || ext == "pbp" -> "psx"
            pathLower.contains("saturn") || imgLower.contains("saturn") -> "saturn"
            pathLower.contains("32x") || imgLower.contains("sega32x") || ext == "32x" -> "sega32x"
            pathLower.contains("gba") || imgLower.contains("gba") || ext in listOf("gba", "agb") -> "gba"
            pathLower.contains("satellaview") || pathLower.contains("bsx") || imgLower.contains("satellaview") || ext == "bs" -> "satellaview"
            pathLower.contains("sufami") || imgLower.contains("sufami") || ext == "st" -> "sufami"
            pathLower.contains("snes") || imgLower.contains("snes") || ext in listOf("sfc", "smc", "fig", "swc") -> "snes"
            pathLower.contains("nes") || imgLower.contains("nes") || ext in listOf("nes", "fds", "fc") -> "nes"
            pathLower.contains("gbc") || imgLower.contains("gbc") -> "gbc"
            pathLower.contains("gb") || imgLower.contains("gb") -> "gb"
            pathLower.contains("megadrive_msu") || pathLower.contains("megadrivemsu") || pathLower.contains("md_msu") || pathLower.contains("msu-md") || pathLower.contains("msumd") -> "megadrive_msu"
            pathLower.contains("megadrive") || pathLower.contains("genesis") || pathLower.contains("segacd") || pathLower.contains("/scd/") || ext in listOf("md", "gen", "smd") -> "megadrive"
            pathLower.contains("mastersystem") || ext == "sms" -> "mastersystem"
            pathLower.contains("gamegear") || ext == "gg" -> "gamegear"
            pathLower.contains("pcenginecd") || pathLower.contains("pcecd") || pathLower.contains("pce-cd") || pathLower.contains("tgcd") || pathLower.contains("tg-cd") || pathLower.contains("turbografx-cd") || imgLower.contains("pcenginecd") -> "pcenginecd"
            pathLower.contains("pce") || pathLower.contains("pcengine") || pathLower.contains("turbografx") || ext == "pce" -> "pce"
            pathLower.contains("supergrafx") || ext == "sgx" -> "supergrafx"
            pathLower.contains("ngpc") -> "ngpc"
            pathLower.contains("ngp") -> "ngp"
            pathLower.contains("wswanc") -> "wswanc"
            pathLower.contains("wswan") || ext in listOf("ws", "wsc") -> "wswan"
            else -> "gba"
        }
    }
}
