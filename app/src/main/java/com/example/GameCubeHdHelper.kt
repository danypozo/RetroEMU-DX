package com.example

import android.content.Context
import android.net.Uri
import android.system.Os
import androidx.documentfile.provider.DocumentFile
import java.io.File
import java.io.RandomAccessFile
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.zip.ZipInputStream

/**
 * Gestiona el sistema "Nintendo GameCube HD" (gchd) sin necesidad de duplicar las ROMs de GameCube (gc).
 *
 * Funcionamiento:
 * 1. El usuario coloca sus ROMs (.iso, .rvz, .gcz, .ciso, .gcm) una única vez en `roms/gc/`.
 * 2. En `roms/gchd/`, el usuario coloca únicamente la subcarpeta o archivo (.zip) con el paquete de texturas HD
 *    nombrado igual que el juego (ej. `roms/gchd/Mario Kart - Double Dash!!/`) o con su GameID (ej. `roms/gchd/GM4E01/`).
 * 3. Al escanear `roms/gchd/`, este helper empareja cada paquete de texturas con su ROM original en `roms/gc/`.
 * 4. Al iniciar un juego desde "GameCube HD", sincroniza/enlaza la carpeta de texturas hacia
 *    `User/Load/Textures/<GameID>/` de Dolphin y activa `HiresTextures = True` / `dolphin_load_custom_textures = enabled`.
 */
object GameCubeHdHelper {

    private const val MIN_VALID_GC_DISC_BYTES = 1024 * 1024L // 1 MB mínimo para considerar un archivo como ROM real y no dummy

    // Mapa en memoria: clave normalizada de ROM -> Carpeta o archivo de texturas en roms/gchd/
    private val romToTextureSourceMap = ConcurrentHashMap<String, File>()
    private val romToTextureUriMap = ConcurrentHashMap<String, Uri>()

    private val ignoredFolderNames = setOf(
        "images", "image", "media", "medias", "downloaded_images", "downloaded_media",
        "boxart", "boxarts", "covers", "wheels", "wheel", "marquee", "marquees",
        "videos", "video", "snaps", "screenshots", "bezels", "bezel", "overlays",
        "saves", "savestates", "states", "bios", "system", "cheats", "manuals",
        "music", "themes", "fondos", "logos", "text"
    )

    private val gameCubeDiscExtensions = setOf(
        "iso", "rvz", "gcz", "ciso", "gcm", "wia", "dol", "elf", "m3u"
    )

    private val gameIdRegex6 = Regex("^[GDPU][A-Z0-9]{5}$", RegexOption.IGNORE_CASE)
    private val gameIdRegex4 = Regex("^[GDPU][A-Z0-9]{3}$", RegexOption.IGNORE_CASE)
    private val gameIdRegex3 = Regex("^[GDPU][A-Z0-9]{2}$", RegexOption.IGNORE_CASE)
    private val embeddedGameIdRegex = Regex("\\b([GDPU][A-Z0-9]{3}(?:[0-9A-Z]{2})?)\\b")

    // Diccionario de respaldo (título normalizado -> prefijo GameID de 3 caracteres) para discos comprimidos (.gcz) o sin cabecera legible
    private val knownGameCubeId3ByNormTitle = mapOf(
        "mariokartdoubledash" to "GM4",
        "luigismansion" to "GLM",
        "supermariosunshine" to "GMS",
        "supersmashbrosmelee" to "GAL",
        "thelegendofzeldathewindwaker" to "GZL",
        "zeldathewindwaker" to "GZL",
        "thelegendofzeldatwilightprincess" to "GZP",
        "zeldatwilightprincess" to "GZP",
        "thelegendofzeldafourswordsadventures" to "G4S",
        "thelegendofzeldacollectorsedition" to "PZLP",
        "metroidprime" to "GM8",
        "metroidprime2echoes" to "G2M",
        "metroidprime2" to "G2M",
        "papermariothethousandyeardoor" to "G8M",
        "papermario" to "G8M",
        "fzerogx" to "GFZ",
        "pikmin" to "GPI",
        "pikmin2" to "GPV",
        "starfoxadventures" to "GSA",
        "starfoxassault" to "GF7",
        "residentevil4" to "G4B",
        "residentevil" to "GBI",
        "residentevil0" to "GBZ",
        "residentevilzero" to "GBZ",
        "residentevil2" to "GHA",
        "residentevil3nemesis" to "GLE",
        "residentevilcodeveronicax" to "GCD",
        "eternaldarknesssanitysrequiem" to "GED",
        "eternaldarkness" to "GED",
        "animalcrossing" to "GAF",
        "soulcaliburii" to "GRS",
        "soulcalibur2" to "GRS",
        "sonicadventure2battle" to "GSN",
        "sonicadventure2" to "GSN",
        "sonicadvdx" to "GXS",
        "sonicadventuredx" to "GXS",
        "sonicheroes" to "G9S",
        "shadowthehedgehog" to "GUP",
        "talesofsymphonia" to "GQS",
        "batenkaitoseternalwingsandthelostocean" to "GKB",
        "batenkaitosorigins" to "GK4",
        "fireemblempathofradiance" to "GFE",
        "kirbyairride" to "GKY",
        "marioparty4" to "GMP",
        "marioparty5" to "GP5",
        "marioparty6" to "GP6",
        "marioparty7" to "GP7",
        "mariopowertennis" to "GOM",
        "mariogolfToadstooltour" to "GFT",
        "mariostrikers" to "G4Q",
        "supermariostrikers" to "G4Q",
        "mariobaseball" to "GYQ",
        "supermonkeyball" to "GMB",
        "supermonkeyball2" to "GM2",
        "pokemoncolosseum" to "GC6",
        "pokemonxdgaleofdarkness" to "GXX",
        "pokemonxd" to "GXX",
        "customrobo" to "GXC",
        "chibirobo" to "GGTI",
        "donkeykongjunglebeat" to "GYB",
        "donkeykonga" to "GKG",
        "warioworld" to "GWW",
        "wariowareincmegapartygame" to "GZW",
        "beyondgoodandevil" to "GGEE",
        "ikaruga" to "GIK",
        "phantasystaronlineepisodeiandii" to "GPO",
        "skiesofarcadialegends" to "GEA",
        "metalgearsolidthetwinsnakes" to "GGS",
        "viewtifuljoe" to "GVJ",
        "viewtifuljoe2" to "G2V",
        "killer7" to "GK7",
        "timesplitters2" to "GTS",
        "timesplittersfutureperfect" to "G3F",
        "needforspeedunderground" to "GND",
        "needforspeedunderground2" to "GUG",
        "needforspeedmostwanted" to "GOW",
        "burnout2pointofimpact" to "GB2",
        "ssxtricky" to "GSX",
        "ssx3" to "Gebe",
        "simpsonshitandrun" to "GHQ",
        "thesimpsonshitandrun" to "GHQ",
        "spongebobsquarepantsbattleforbikinibottom" to "GQP",
        "spyroenterThedragonfly" to "GS8",
        "crashbandicootThewrathofcortex" to "GCB",
        "spiderman2" to "GK2",
        "mariokartarcadegp" to "GKP",
        "mariokartgp" to "GKP",
        "mariokartgp1" to "GKP",
        "mkartagp" to "GKP",
        "mkagp" to "GKP",
        "mkagp1" to "GKP",
        "mariokartarcadegp2" to "GNL",
        "mariokartgp2" to "GNL",
        "mkartagp2" to "GNL",
        "mkartag2" to "GNL",
        "mkagp2" to "GNL",
        "fzeroax" to "GGG",
        "fzeroaxmonsterride" to "GHA",
        "fzeroaxm" to "GHA",
        "virtuastriker2002" to "GEY",
        "vs2002" to "GEY",
        "virtuastriker3ver2002" to "GVS",
        "vstrik3c" to "GVS",
        "virtuastriker4" to "GHZ",
        "vs4" to "GHZ",
        "virtuastriker4ver2006" to "GLK",
        "vs42006" to "GLK",
        "gekitouproyakyuu" to "GKY",
        "gekitou" to "GKY"
    )

    /**
     * Lee el GameID de 6 caracteres (ej. "GM4P01", "GM4E01", "GLME01") directamente de la cabecera
     * de un disco de GameCube o Wii (.iso, .gcm, .ciso, .rvz, .wia, .wbfs).
     */
    fun readGameCubeDiscId(context: Context, romUri: Uri, fallbackFileName: String? = null): String? {
        try {
            val file = if (romUri.scheme == "file") romUri.path?.let { File(it) } else null
            if (file != null && file.exists() && file.canRead() && file.length() > 128L) {
                readGameCubeDiscIdFromFile(file)?.let { return it }
            }
            context.contentResolver.openInputStream(romUri)?.use { stream ->
                val header = ByteArray(1024)
                var totalRead = 0
                while (totalRead < header.size) {
                    val r = stream.read(header, totalRead, header.size - totalRead)
                    if (r <= 0) break
                    totalRead += r
                }
                if (totalRead >= 6) {
                    parseDiscIdFromHeaderBytes(header, totalRead)?.let { return it }
                }
            }
        } catch (_: Exception) {}

        // Fallback por nombre de archivo si es un .gcz comprimido o no se pudo leer cabecera
        val nameToCheck = fallbackFileName ?: romUri.lastPathSegment ?: ""
        if (nameToCheck.isNotBlank()) {
            embeddedGameIdRegex.find(nameToCheck)?.groupValues?.getOrNull(1)?.uppercase(Locale.ROOT)?.let {
                if (it.length == 6) return it
            }
            val norm = normalizeTitleForMatch(nameToCheck)
            for ((k, id3) in knownGameCubeId3ByNormTitle) {
                if (norm == k || (norm.length >= 5 && (norm.contains(k) || k.contains(norm)))) {
                    return "${id3.take(3)}E01"
                }
            }
        }
        return null
    }

    fun readGameCubeDiscIdFromFile(file: File): String? {
        if (!file.exists() || !file.isFile || file.length() < 64L) return null
        try {
            RandomAccessFile(file, "r").use { raf ->
                val header = ByteArray(1024)
                val read = raf.read(header)
                if (read >= 6) {
                    // Si es CISO ("CISO"), la cabecera de GameCube/Wii empieza en 0x8000 (32768)
                    if (header[0] == 'C'.code.toByte() && header[1] == 'I'.code.toByte() &&
                        header[2] == 'S'.code.toByte() && header[3] == 'O'.code.toByte() &&
                        file.length() >= 0x8010L
                    ) {
                        raf.seek(0x8000L)
                        val cisoHeader = ByteArray(64)
                        val cRead = raf.read(cisoHeader)
                        if (cRead >= 6) {
                            val cisoId = String(cisoHeader, 0, 6, Charsets.US_ASCII).trim()
                            if (isValidGameCubeId(cisoId)) return cisoId.uppercase(Locale.ROOT)
                        }
                    }
                    parseDiscIdFromHeaderBytes(header, read)?.let { return it }
                }
            }
        } catch (_: Exception) {}

        val norm = normalizeTitleForMatch(file.name)
        for ((k, id3) in knownGameCubeId3ByNormTitle) {
            if (norm == k || (norm.length >= 5 && (norm.contains(k) || k.contains(norm)))) {
                return "${id3.take(3)}E01"
            }
        }
        return null
    }

    private fun parseDiscIdFromHeaderBytes(header: ByteArray, length: Int): String? {
        // 0. Formato WBFS ("WBFS"): la cabecera de disco de Wii de 6 bytes comienza en 0x200 (512)
        if (length >= 0x220 &&
            header[0] == 'W'.code.toByte() && header[1] == 'B'.code.toByte() &&
            header[2] == 'F'.code.toByte() && header[3] == 'S'.code.toByte()
        ) {
            val wbfsId = String(header, 0x200, 6, Charsets.US_ASCII).trim()
            if (isValidGameCubeId(wbfsId)) return wbfsId.uppercase(Locale.ROOT)
        }

        // 1. Formato RVZ / WIA: cabecera "RVZ\x01" o "WIA\x01"
        // En WIA/RVZ (wia_header_t = 0x48 bytes, wia_disc_t empieza en 0x48 y dhead[128] está en 0x58)
        if (length >= 64 &&
            ((header[0] == 'R'.code.toByte() && header[1] == 'V'.code.toByte() && header[2] == 'Z'.code.toByte()) ||
             (header[0] == 'W'.code.toByte() && header[1] == 'I'.code.toByte() && header[2] == 'A'.code.toByte()))
        ) {
            val candidateOffsets = intArrayOf(0x58, 0x48, 0x54, 0x5C, 0x60)
            for (off in candidateOffsets) {
                if (length >= off + 6) {
                    val rvzId = String(header, off, 6, Charsets.US_ASCII).trim()
                    if (isValidGameCubeId(rvzId)) return rvzId.uppercase(Locale.ROOT)
                }
            }
            // Escaneo de seguridad entre 0x40 y 0x90 buscando el GameID + Magic Word 0xC2339F3D (GC en +0x1C) o 0x5D1C9EA3 (Wii en +0x18)
            val maxScan = minOf(length - 6, 0x90)
            for (off in 0x40..maxScan) {
                val cand = String(header, off, 6, Charsets.US_ASCII)
                if (isValidGameCubeId(cand)) {
                    val isGcMagic = length >= off + 0x20 &&
                        header[off + 0x1C] == 0xC2.toByte() &&
                        header[off + 0x1D] == 0x33.toByte() &&
                        header[off + 0x1E] == 0x9F.toByte() &&
                        header[off + 0x1F] == 0x3D.toByte()
                    val isWiiMagic = length >= off + 0x1C &&
                        header[off + 0x18] == 0x5D.toByte() &&
                        header[off + 0x19] == 0x1C.toByte() &&
                        header[off + 0x1A] == 0x9E.toByte() &&
                        header[off + 0x1B] == 0xA3.toByte()
                    if (isGcMagic || isWiiMagic) {
                        return cand.uppercase(Locale.ROOT)
                    }
                }
            }
        }

        // 2. ISO / GCM estándar: los primeros 6 bytes 0x00..0x05 son el GameID
        val rawId = String(header, 0, 6, Charsets.US_ASCII).trim()
        if (isValidGameCubeId(rawId)) {
            return rawId.uppercase(Locale.ROOT)
        }
        return null
    }

    private fun isValidGameCubeId(candidate: String): Boolean {
        if (candidate.length != 6) return false
        return candidate.all { it in 'A'..'Z' || it in '0'..'9' } &&
            candidate[0] in listOf('G', 'D', 'P', 'U', 'R', 'S', 'W', 'H', 'C', 'N', 'F', 'L', 'M', 'J', 'Q', 'X')
    }

    private fun normalizeTitleForMatch(raw: String): String {
        val noExt = raw.substringAfterLast('/').substringBeforeLast('.')
        val noParens = noExt.replace(Regex("\\([^)]*\\)"), " ")
            .replace(Regex("\\[[^\\]]*\\]"), " ")
        return BoxartManager.deepCleanTitle(noParens)
            .lowercase(Locale.ROOT)
            .replace(Regex("[^a-z0-9]"), "")
    }

    private fun loadBaseGcCatalog(
        context: Context,
        existingGcRoms: List<RomItem>,
        gcFolderUriFallback: Uri?
    ): List<RomItem> {
        val validExisting = existingGcRoms.filter { it.sizeBytes > MIN_VALID_GC_DISC_BYTES || isUriPointingToValidDisc(context, it.uri) }
        if (validExisting.isNotEmpty()) return validExisting

        val gcDir = SystemPathResolver.getRomDirectory(context, "gc", autoCreate = false)
            ?: gcFolderUriFallback?.let { BoxartManager.resolveDirectoryFromUri(it) }
        if (gcDir != null && gcDir.exists() && gcDir.isDirectory) {
            val directFiles = gcDir.listFiles()?.filter { f ->
                f.isFile && f.length() > MIN_VALID_GC_DISC_BYTES && f.extension.lowercase(Locale.ROOT) in gameCubeDiscExtensions
            } ?: emptyList()
            if (directFiles.isNotEmpty()) {
                return directFiles.map { f ->
                    RomItem(
                        uri = Uri.fromFile(f),
                        fileName = f.name,
                        internalTitle = BoxartManager.cleanTitle(f.nameWithoutExtension),
                        sizeBytes = f.length(),
                        extension = f.extension.lowercase(Locale.ROOT),
                        systemTag = "GC"
                    )
                }
            }
        }

        val gcUri = gcFolderUriFallback ?: SystemPathResolver.getRomDirectoryUri(context, "gc")
        if (gcUri != null) {
            return RomManager(context).scanFolder(gcUri, forceRefresh = false, overrideSystemTag = "Nintendo GameCube")
        }
        return emptyList()
    }

    private fun isUriPointingToValidDisc(context: Context, uri: Uri): Boolean {
        try {
            if (uri.scheme == "file") {
                val f = uri.path?.let { File(it) }
                return f != null && f.exists() && f.isFile && f.length() > MIN_VALID_GC_DISC_BYTES
            }
            val resolved = BoxartManager.resolveDirectoryFromUri(uri)
            if (resolved != null && resolved.exists() && resolved.isFile && resolved.length() > MIN_VALID_GC_DISC_BYTES) {
                return true
            }
            val doc = DocumentFile.fromSingleUri(context, uri)
            if (doc != null && doc.exists() && doc.length() > MIN_VALID_GC_DISC_BYTES) {
                return true
            }
        } catch (_: Exception) {}
        return false
    }

    /**
     * Resuelve el archivo físico real en `roms/gc/` para un juego de `GCHD` (incluso si `rom.uri`
     * apuntaba por error a un archivo inexistente o de 0 bytes en `roms/gchd/Mario Kart - Double Dash!!.rvz`).
     */
    fun resolveRealGcRom(
        context: Context,
        rom: RomItem,
        existingGcRoms: List<RomItem>,
        gcFolderUriFallback: Uri?
    ): RomItem? {
        // 1. ¿El URI actual ya apunta a una ROM física válida (> 1 MB)?
        if (rom.uri.scheme == "file") {
            val f = rom.uri.path?.let { File(it) }
            if (f != null && f.exists() && f.isFile && f.length() > MIN_VALID_GC_DISC_BYTES) {
                return rom.copy(sizeBytes = f.length(), systemTag = "GCHD")
            }
        }

        // 2. Comprobar directamente en la carpeta física roms/gc/ por nombre de archivo exacto
        val cleanFileName = rom.fileName.substringAfterLast('/')
        val gcDir = SystemPathResolver.getRomDirectory(context, "gc", autoCreate = false)
            ?: gcFolderUriFallback?.let { BoxartManager.resolveDirectoryFromUri(it) }
        if (gcDir != null && gcDir.exists() && gcDir.isDirectory) {
            val exactInGc = File(gcDir, cleanFileName)
            if (exactInGc.exists() && exactInGc.isFile && exactInGc.length() > MIN_VALID_GC_DISC_BYTES) {
                TelemetryLogger.log("GCHD", "⚡ Resuelta ROM base directa en roms/gc/: ${exactInGc.absolutePath} (${exactInGc.length()} bytes)")
                return mergeGchdMetadata(
                    baseGcRom = RomItem(
                        uri = Uri.fromFile(exactInGc),
                        fileName = exactInGc.name,
                        internalTitle = rom.internalTitle.ifBlank { exactInGc.nameWithoutExtension },
                        sizeBytes = exactInGc.length(),
                        extension = exactInGc.extension.lowercase(Locale.ROOT),
                        systemTag = "GCHD"
                    ),
                    metaSource = rom
                )
            }
        }

        // 3. Buscar en el catálogo completo de roms/gc/ por nombre, título normalizado o GameID
        val baseGcRoms = loadBaseGcCatalog(context, existingGcRoms, gcFolderUriFallback)
        if (baseGcRoms.isEmpty()) return null

        val targetStem = cleanFileName.substringBeforeLast('.')
        val targetNorm = normalizeTitleForMatch(targetStem)
        val titleNorm = normalizeTitleForMatch(rom.internalTitle)

        val matched = baseGcRoms.firstOrNull { it.fileName.substringAfterLast('/').equals(cleanFileName, ignoreCase = true) }
            ?: baseGcRoms.firstOrNull { it.fileName.substringAfterLast('/').substringBeforeLast('.').equals(targetStem, ignoreCase = true) }
            ?: baseGcRoms.firstOrNull { normalizeTitleForMatch(it.fileName) == targetNorm && targetNorm.length >= 3 }
            ?: baseGcRoms.firstOrNull { normalizeTitleForMatch(it.internalTitle) == titleNorm && titleNorm.length >= 3 }
            ?: baseGcRoms.firstOrNull {
                val n = normalizeTitleForMatch(it.fileName)
                n.length >= 4 && targetNorm.length >= 4 && (n.contains(targetNorm) || targetNorm.contains(n)) &&
                    !BoxartManager.isSequelMismatch(targetStem, it.fileName.substringBeforeLast('.'))
            }

        if (matched != null) {
            TelemetryLogger.log("GCHD", "⚡ Emparejada ROM GCHD '${rom.fileName}' con ROM base en roms/gc/: '${matched.fileName}' (${matched.sizeBytes} bytes)")
            return mergeGchdMetadata(matched, rom)
        }
        return null
    }

    private fun mergeGchdMetadata(baseGcRom: RomItem, metaSource: RomItem?): RomItem {
        if (metaSource == null) return baseGcRom.copy(systemTag = "GCHD")
        return baseGcRom.copy(
            internalTitle = metaSource.internalTitle.takeIf { it.isNotBlank() } ?: baseGcRom.internalTitle,
            systemTag = "GCHD"
        )
    }

    /**
     * Escanea la carpeta `roms/gchd/` y empareja cada subcarpeta o paquete de texturas con su ROM
     * correspondiente en `roms/gc/` sin necesidad de duplicar la ROM.
     */
    fun scanGameCubeHdRoms(
        context: Context,
        gchdTreeUri: Uri?,
        gchdDir: File?,
        existingGcRoms: List<RomItem>,
        gcFolderUriFallback: Uri?,
        gamelistEntries: List<RomItem> = emptyList()
    ): List<RomItem> {
        val result = mutableListOf<RomItem>()
        val seenRomUris = HashSet<String>()

        // 1. Obtener el catálogo base de ROMs de GameCube normal (roms/gc/)
        val baseGcRoms = loadBaseGcCatalog(context, existingGcRoms, gcFolderUriFallback)

        // Pre-indexar las ROMs base de GameCube por nombre limpio y por GameID de cabecera
        data class IndexedGcRom(
            val rom: RomItem,
            val rawStem: String,
            val normTitle: String,
            val gameId6: String?,
            val gameId4: String?,
            val gameId3: String?
        )

        val indexedGc = baseGcRoms.map { rom ->
            val stem = rom.fileName.substringAfterLast('/').substringBeforeLast('.')
            val norm = normalizeTitleForMatch(stem)
            val id6 = readGameCubeDiscId(context, rom.uri, rom.fileName)
            IndexedGcRom(
                rom = rom,
                rawStem = stem,
                normTitle = norm,
                gameId6 = id6,
                gameId4 = id6?.take(4),
                gameId3 = id6?.take(3) ?: knownGameCubeId3ByNormTitle[norm]
            )
        }

        // Mapa auxiliar de metadatos procedentes de roms/gchd/gamelist.xml
        val gamelistMetaByNorm = HashMap<String, RomItem>()
        for (entry in gamelistEntries) {
            val n1 = normalizeTitleForMatch(entry.fileName)
            val n2 = normalizeTitleForMatch(entry.internalTitle)
            if (n1.isNotBlank()) gamelistMetaByNorm[n1] = entry
            if (n2.isNotBlank()) gamelistMetaByNorm[n2] = entry
        }

        fun findGamelistMetaFor(rom: RomItem, folderName: String? = null): RomItem? {
            val nFile = normalizeTitleForMatch(rom.fileName)
            val nTitle = normalizeTitleForMatch(rom.internalTitle)
            val nFolder = folderName?.let { normalizeTitleForMatch(it) }
            return gamelistMetaByNorm[nFile]
                ?: gamelistMetaByNorm[nTitle]
                ?: (if (nFolder != null) gamelistMetaByNorm[nFolder] else null)
        }

        fun matchBaseRom(entryName: String, childHints: List<String> = emptyList()): IndexedGcRom? {
            if (indexedGc.isEmpty()) return null
            val cleanEntryStem = entryName.substringAfterLast('/').substringBeforeLast('.')
            val entryUpper = cleanEntryStem.uppercase(Locale.ROOT).trim()
            val entryNorm = normalizeTitleForMatch(cleanEntryStem)

            // A. Coincidencia directa por GameID de 6, 4 o 3 caracteres en el nombre de la carpeta o subcarpetas internas
            val candidateIds = mutableListOf<String>()
            if (gameIdRegex6.matches(entryUpper) || gameIdRegex4.matches(entryUpper) || gameIdRegex3.matches(entryUpper)) {
                candidateIds.add(entryUpper)
            }
            embeddedGameIdRegex.findAll(cleanEntryStem).forEach { m ->
                candidateIds.add(m.groupValues[1].uppercase(Locale.ROOT))
            }
            for (hint in childHints) {
                val hUp = hint.substringBeforeLast('.').uppercase(Locale.ROOT).trim()
                if (gameIdRegex6.matches(hUp) || gameIdRegex4.matches(hUp) || gameIdRegex3.matches(hUp)) {
                    candidateIds.add(hUp)
                }
            }
            knownGameCubeId3ByNormTitle[entryNorm]?.let { candidateIds.add(it.uppercase(Locale.ROOT)) }

            for (cid in candidateIds) {
                val byId = indexedGc.firstOrNull {
                    (cid.length == 6 && it.gameId6.equals(cid, ignoreCase = true)) ||
                        (cid.length >= 4 && it.gameId4.equals(cid.take(4), ignoreCase = true)) ||
                        (cid.length >= 3 && it.gameId3.equals(cid.take(3), ignoreCase = true))
                }
                if (byId != null) return byId
            }

            // B. Coincidencia exacta de stem o título normalizado
            indexedGc.firstOrNull { it.rawStem.equals(cleanEntryStem, ignoreCase = true) }?.let { return it }
            if (entryNorm.length >= 3) {
                indexedGc.firstOrNull { it.normTitle == entryNorm }?.let { return it }
                indexedGc.firstOrNull {
                    it.normTitle.length >= 4 && (it.normTitle.contains(entryNorm) || entryNorm.contains(it.normTitle)) &&
                        !BoxartManager.isSequelMismatch(cleanEntryStem, it.rawStem)
                }?.let { return it }
            }
            return null
        }

        // 2. Escanear físicamente roms/gchd/ si es accesible como File
        val physicalDir = gchdDir ?: gchdTreeUri?.let { BoxartManager.resolveDirectoryFromUri(it) }
        if (physicalDir != null && physicalDir.exists() && physicalDir.isDirectory) {
            val children = physicalDir.listFiles() ?: emptyArray()
            for (child in children) {
                val name = child.name
                val lower = name.lowercase(Locale.ROOT).trim()
                if (name.startsWith(".") || lower in ignoredFolderNames || lower == "gamelist.xml") continue

                if (child.isDirectory) {
                    val subFiles = child.listFiles() ?: emptyArray()
                    // ¿Hay una ROM real (> 1 MB) dentro de esta subcarpeta?
                    val directDisc = subFiles.firstOrNull {
                        it.isFile && it.length() > MIN_VALID_GC_DISC_BYTES &&
                            it.extension.lowercase(Locale.ROOT) in gameCubeDiscExtensions
                    }
                    if (directDisc != null) {
                        val uriStr = Uri.fromFile(directDisc).toString()
                        if (seenRomUris.add(uriStr)) {
                            registerTextureSourceForRom(directDisc.name, name, null, child)
                            val rawItem = RomItem(
                                uri = Uri.fromFile(directDisc),
                                fileName = directDisc.name,
                                internalTitle = name,
                                sizeBytes = directDisc.length(),
                                extension = directDisc.extension.lowercase(Locale.ROOT),
                                systemTag = "GCHD"
                            )
                            result.add(mergeGchdMetadata(rawItem, findGamelistMetaFor(rawItem, name)))
                        }
                    } else {
                        val subHints = subFiles.take(30).map { it.name }
                        val matched = matchBaseRom(name, subHints)
                        if (matched != null) {
                            val uriStr = matched.rom.uri.toString()
                            val baseRom = matched.rom
                            registerTextureSourceForRom(baseRom.fileName, name, matched.gameId6, child)
                            if (seenRomUris.add(uriStr)) {
                                result.add(mergeGchdMetadata(baseRom, findGamelistMetaFor(baseRom, name)))
                            }
                        }
                    }
                } else if (child.isFile) {
                    val ext = child.extension.lowercase(Locale.ROOT)
                    if (ext in gameCubeDiscExtensions && child.length() > MIN_VALID_GC_DISC_BYTES) {
                        // El usuario puso directamente una ISO/RVZ completa (>1MB) en roms/gchd/
                        val uriStr = Uri.fromFile(child).toString()
                        if (seenRomUris.add(uriStr)) {
                            val rawItem = RomItem(
                                uri = Uri.fromFile(child),
                                fileName = child.name,
                                internalTitle = child.nameWithoutExtension,
                                sizeBytes = child.length(),
                                extension = ext,
                                systemTag = "GCHD"
                            )
                            result.add(mergeGchdMetadata(rawItem, findGamelistMetaFor(rawItem)))
                        }
                    } else if (ext in gameCubeDiscExtensions || ext in setOf("zip", "7z", "gchd")) {
                        // Archivo marcador dummy (0 bytes) o paquete de texturas comprimido (.zip/.7z/.gchd) en roms/gchd/
                        val matched = matchBaseRom(child.nameWithoutExtension)
                        if (matched != null) {
                            val uriStr = matched.rom.uri.toString()
                            val baseRom = matched.rom
                            if (ext in setOf("zip", "7z")) {
                                registerTextureSourceForRom(baseRom.fileName, child.nameWithoutExtension, matched.gameId6, child)
                            }
                            if (seenRomUris.add(uriStr)) {
                                result.add(mergeGchdMetadata(baseRom, findGamelistMetaFor(baseRom, child.nameWithoutExtension)))
                            }
                        }
                    }
                }
            }

            // 2b. Si había entradas en roms/gchd/gamelist.xml que aún no se han añadido, emparejarlas con roms/gc/
            for (gEntry in gamelistEntries) {
                val matched = matchBaseRom(gEntry.fileName) ?: matchBaseRom(gEntry.internalTitle)
                if (matched != null && seenRomUris.add(matched.rom.uri.toString())) {
                    result.add(mergeGchdMetadata(matched.rom, gEntry))
                }
            }

            return result.sortedBy { it.internalTitle.lowercase(Locale.ROOT) }
        }

        // 3. Fallback SAF usando SafFastHelper (consulta masiva en una sola llamada IPC) si no hay acceso File directo
        if (gchdTreeUri != null) {
            try {
                val files = SafFastHelper.listChildren(context, gchdTreeUri)
                for (f in files) {
                    val name = f.name
                    val lower = name.lowercase(Locale.ROOT).trim()
                    if (name.startsWith(".") || lower in ignoredFolderNames || lower == "gamelist.xml") continue
                    if (f.isDirectory) {
                        val subHints = SafFastHelper.listChildren(context, f.uri).take(20).map { it.name }
                        val matched = matchBaseRom(name, subHints)
                        if (matched != null && seenRomUris.add(matched.rom.uri.toString())) {
                            val baseRom = matched.rom
                            romToTextureUriMap[baseRom.fileName.lowercase(Locale.ROOT)] = f.uri
                            result.add(mergeGchdMetadata(baseRom, findGamelistMetaFor(baseRom, name)))
                        }
                    } else {
                        val ext = name.substringAfterLast('.', "").lowercase(Locale.ROOT)
                        if (ext in setOf("zip", "7z", "gchd") || (ext in gameCubeDiscExtensions && f.sizeBytes in 1L..MIN_VALID_GC_DISC_BYTES)) {
                            val matched = matchBaseRom(name.substringBeforeLast('.'))
                            if (matched != null && seenRomUris.add(matched.rom.uri.toString())) {
                                val baseRom = matched.rom
                                romToTextureUriMap[baseRom.fileName.lowercase(Locale.ROOT)] = f.uri
                                result.add(mergeGchdMetadata(baseRom, findGamelistMetaFor(baseRom, name)))
                            }
                        }
                    }
                }
            } catch (_: Exception) {}
        }

        return result.sortedBy { it.internalTitle.lowercase(Locale.ROOT) }
    }

    private fun registerTextureSourceForRom(
        romFileName: String,
        folderOrZipName: String,
        gameId6: String?,
        source: File
    ) {
        val rawLower = romFileName.lowercase(Locale.ROOT)
        val baseLower = romFileName.substringAfterLast('/').lowercase(Locale.ROOT)
        val normRom = normalizeTitleForMatch(baseLower)
        romToTextureSourceMap[rawLower] = source
        romToTextureSourceMap[baseLower] = source
        romToTextureSourceMap[folderOrZipName.lowercase(Locale.ROOT)] = source
        if (normRom.isNotBlank()) {
            romToTextureSourceMap[normRom] = source
        }
        if (gameId6 != null) {
            romToTextureSourceMap[gameId6.lowercase(Locale.ROOT)] = source
            romToTextureSourceMap[gameId6.take(4).lowercase(Locale.ROOT)] = source
            romToTextureSourceMap[gameId6.take(3).lowercase(Locale.ROOT)] = source
        }
    }

    /**
     * Prepara e inyecta el paquete de texturas HD de `roms/gchd/` en los directorios `Load/Textures/<GameID>/`
     * de Dolphin justo antes de iniciar un juego desde "Nintendo GameCube HD".
     */
    fun prepareHdTexturesForLaunch(
        context: Context,
        rom: RomItem,
        gchdFolderUri: Uri?,
        saveDirFile: File? = null,
        sysDirFile: File? = null,
        extraSaveDirs: List<File> = emptyList()
    ) {
        try {
            val baseKey = rom.fileName.substringAfterLast('/').lowercase(Locale.ROOT)
            val romNorm = normalizeTitleForMatch(baseKey)
            val gameId6 = readGameCubeDiscId(context, rom.uri, rom.fileName)
            val gameId4 = gameId6?.take(4)
            val gameId3 = gameId6?.take(3) ?: knownGameCubeId3ByNormTitle[romNorm]

            val gchdDir = gchdFolderUri?.let { BoxartManager.resolveDirectoryFromUri(it) }
                ?: SystemPathResolver.getRomDirectory(context, "gchd", autoCreate = false)

            val rawKey = rom.fileName.lowercase(Locale.ROOT)

            var textureSource: File? = romToTextureSourceMap[rawKey]
                ?: romToTextureSourceMap[baseKey]
                ?: romToTextureSourceMap[romNorm]
                ?: (gameId6?.let { romToTextureSourceMap[it.lowercase(Locale.ROOT)] })
                ?: (gameId4?.let { romToTextureSourceMap[it.lowercase(Locale.ROOT)] })
                ?: (gameId3?.let { romToTextureSourceMap[it.lowercase(Locale.ROOT)] })

            if ((textureSource == null || !textureSource.exists()) && gchdDir != null && gchdDir.exists()) {
                textureSource = findMatchingTextureSourceInDir(gchdDir, baseKey, romNorm, gameId6, gameId4, gameId3)
            }

            if (textureSource == null || !textureSource.exists()) {
                TelemetryLogger.log("GCHD", "⚠️ No se encontró carpeta de texturas en gchd para '${rom.fileName}' (GameID=${gameId6 ?: gameId3 ?: "?"})")
                return
            }

            // Desempaquetar subcarpetas anidadas tipo User/Load/Textures/<ID>, Load/Textures/<ID>, o <ID>
            val effectiveSourceDir: File = if (textureSource.isFile && textureSource.extension.equals("zip", ignoreCase = true)) {
                val packId = gameId6 ?: textureSource.nameWithoutExtension
                val extractTarget = File(context.cacheDir, "gchd_textures/$packId")
                val stampFile = File(extractTarget, ".gchd_stamp")
                val expectedStamp = "${textureSource.name}:${textureSource.length()}:${textureSource.lastModified()}"
                if (!stampFile.exists() || stampFile.readText().trim() != expectedStamp) {
                    extractTarget.deleteRecursively()
                    extractTarget.mkdirs()
                    try {
                        ZipInputStream(textureSource.inputStream().buffered()).use { zis ->
                            var entry = zis.nextEntry
                            while (entry != null) {
                                if (!entry.isDirectory) {
                                    val safeName = entry.name.replace("\\", "/")
                                    val outFile = File(extractTarget, safeName)
                                    if (outFile.canonicalPath.startsWith(extractTarget.canonicalPath)) {
                                        outFile.parentFile?.mkdirs()
                                        outFile.outputStream().use { out -> zis.copyTo(out) }
                                    }
                                }
                                zis.closeEntry()
                                entry = zis.nextEntry
                            }
                        }
                        stampFile.writeText(expectedStamp)
                    } catch (e: Exception) {
                        TelemetryLogger.logError("GCHD", "Error descomprimiendo paquete de texturas zip", e)
                    }
                }
                unwrapTexturePackRoot(extractTarget, gameId6, gameId4, gameId3)
            } else {
                unwrapTexturePackRoot(textureSource, gameId6, gameId4, gameId3)
            }

            // Generar todas las variantes de ID que Dolphin puede consultar (6 chars, 4 chars, 3 chars y variantes regionales PAL/USA/JPN)
            val targetIds = buildList {
                if (gameId6 != null) add(gameId6.uppercase(Locale.ROOT))
                if (gameId4 != null) add(gameId4.uppercase(Locale.ROOT))
                if (gameId3 != null && gameId3.length == 3) {
                    val id3Up = gameId3.uppercase(Locale.ROOT)
                    add(id3Up)
                    add("${id3Up}E01")
                    add("${id3Up}P01")
                    add("${id3Up}J01")
                }
                val srcNameUp = effectiveSourceDir.name.uppercase(Locale.ROOT)
                if (gameIdRegex6.matches(srcNameUp) || gameIdRegex4.matches(srcNameUp) || gameIdRegex3.matches(srcNameUp)) {
                    add(srcNameUp)
                    if (srcNameUp.length >= 3) add(srcNameUp.take(3))
                }
            }.distinct()

            val idsToLink = if (targetIds.isNotEmpty()) targetIds else listOf(effectiveSourceDir.nameWithoutExtension)

            val userDirs = buildList {
                if (saveDirFile != null) {
                    add(File(saveDirFile, "User"))
                    add(File(saveDirFile, "dolphin-emu/User"))
                }
                if (sysDirFile != null) {
                    add(File(sysDirFile, "dolphin-emu/User"))
                    add(File(sysDirFile, "User"))
                }
                for (extra in extraSaveDirs) {
                    add(File(extra, "User"))
                    add(File(extra, "dolphin-emu/User"))
                }
                add(File(context.filesDir, "saves/User"))
                add(File(context.filesDir, "saves/dolphin-emu/User"))
            }.distinctBy { it.absolutePath }

            for (userDir in userDirs) {
                val loadRoot = File(userDir, "Load/Textures")
                loadRoot.mkdirs()
                setDolphinGfxIniHiresTextures(userDir, enabled = true)
                for (id in idsToLink) {
                    val destDir = File(loadRoot, id)
                    linkTextureDirectory(effectiveSourceDir, destDir)
                }
            }

            TelemetryLogger.log(
                "GCHD",
                "✨ Texturas HD preparadas para '${rom.fileName}' (IDs: ${idsToLink.joinToString("/")}) desde '${effectiveSourceDir.absolutePath}'"
            )
        } catch (e: Exception) {
            TelemetryLogger.logError("GCHD", "Error preparando texturas HD para ${rom.fileName}", e)
        }
    }

    /**
     * Desactiva la carga de texturas HD en GFX.ini y elimina enlaces simbólicos de `Load/Textures`
     * cuando se inicia un juego desde GameCube estándar (`GC`) o Wii (`WII`), garantizando que solo
     * `GCHD` cargue el paquete de texturas HD.
     */
    fun disableHdTexturesForStandardLaunch(
        context: Context,
        saveDirFile: File? = null,
        sysDirFile: File? = null,
        extraSaveDirs: List<File> = emptyList()
    ) {
        try {
            val userDirs = buildList {
                if (saveDirFile != null) {
                    add(File(saveDirFile, "User"))
                    add(File(saveDirFile, "dolphin-emu/User"))
                }
                if (sysDirFile != null) {
                    add(File(sysDirFile, "dolphin-emu/User"))
                    add(File(sysDirFile, "User"))
                }
                for (extra in extraSaveDirs) {
                    add(File(extra, "User"))
                    add(File(extra, "dolphin-emu/User"))
                }
                add(File(context.filesDir, "saves/User"))
                add(File(context.filesDir, "saves/dolphin-emu/User"))
            }.distinctBy { it.absolutePath }

            for (userDir in userDirs) {
                setDolphinGfxIniHiresTextures(userDir, enabled = false)
                val loadRoot = File(userDir, "Load/Textures")
                if (loadRoot.exists()) {
                    val children = loadRoot.listFiles() ?: emptyArray()
                    for (child in children) {
                        try {
                            val lstat = Os.lstat(child.absolutePath)
                            if (android.system.OsConstants.S_ISLNK(lstat.st_mode)) {
                                child.delete()
                            } else if (child.isDirectory) {
                                // Si contiene enlaces simbólicos de primer nivel creados por linkTextureDirectory, eliminarlos
                                val subFiles = child.listFiles() ?: emptyArray()
                                var allSymlinks = subFiles.isNotEmpty()
                                for (sub in subFiles) {
                                    val subStat = Os.lstat(sub.absolutePath)
                                    if (android.system.OsConstants.S_ISLNK(subStat.st_mode)) {
                                        sub.delete()
                                    } else {
                                        allSymlinks = false
                                    }
                                }
                                if (allSymlinks || (child.list()?.isEmpty() == true)) {
                                    child.delete()
                                }
                            }
                        } catch (_: Exception) {}
                    }
                }
            }
            TelemetryLogger.log("GC", "💿 Modo GameCube Estándar: Texturas HD desactivadas (HiresTextures = False)")
        } catch (e: Exception) {
            TelemetryLogger.logError("GC", "Error desactivando texturas HD para modo estándar", e)
        }
    }

    private fun findMatchingTextureSourceInDir(
        gchdDir: File,
        baseKey: String,
        romNorm: String,
        gameId6: String?,
        gameId4: String?,
        gameId3: String?
    ): File? {
        val searchRoots = buildList {
            add(gchdDir)
            File(gchdDir, "textures").takeIf { it.exists() && it.isDirectory }?.let { add(it) }
            File(gchdDir, "Textures").takeIf { it.exists() && it.isDirectory }?.let { add(it) }
            File(gchdDir, "Load/Textures").takeIf { it.exists() && it.isDirectory }?.let { add(it) }
        }

        val validCandidates = mutableListOf<File>()
        for (root in searchRoots) {
            val children = root.listFiles() ?: continue
            for (f in children) {
                val fName = f.name
                val fLower = fName.lowercase(Locale.ROOT)
                if (fName.startsWith(".") || fLower in ignoredFolderNames || fLower == "gamelist.xml") continue
                if (!f.isDirectory && f.extension.lowercase(Locale.ROOT) !in setOf("zip", "7z")) continue

                validCandidates.add(f)
                val fStem = if (f.isDirectory) fName else f.nameWithoutExtension
                val fUpper = fStem.uppercase(Locale.ROOT).trim()
                val fNorm = normalizeTitleForMatch(fStem)

                val idMatch = (gameId6 != null && fUpper == gameId6.uppercase(Locale.ROOT)) ||
                    (gameId4 != null && fUpper.startsWith(gameId4.uppercase(Locale.ROOT))) ||
                    (gameId3 != null && (fUpper == gameId3.uppercase(Locale.ROOT) || (fUpper.length == 6 && fUpper.startsWith(gameId3.uppercase(Locale.ROOT)))))

                val nameMatch = fStem.equals(baseKey.substringBeforeLast('.'), ignoreCase = true) ||
                    (romNorm.length >= 3 && (fNorm == romNorm || (fNorm.length >= 4 && (fNorm.contains(romNorm) || romNorm.contains(fNorm)))))

                if (idMatch || nameMatch) return f

                // ¿Contiene internamente una subcarpeta con el GameID (ej. roms/gchd/Pack/GM4E01/)?
                if (f.isDirectory && gameId3 != null) {
                    val subMatch = f.listFiles()?.firstOrNull { sub ->
                        sub.isDirectory && sub.name.uppercase(Locale.ROOT).startsWith(gameId3.uppercase(Locale.ROOT))
                    }
                    if (subMatch != null) return subMatch
                }
            }
        }

        // Si solo hay una única carpeta de texturas en roms/gchd/, usarla como fallback directo
        if (validCandidates.size == 1) {
            return validCandidates.first()
        }
        return null
    }

    private fun unwrapTexturePackRoot(
        source: File,
        gameId6: String?,
        gameId4: String?,
        gameId3: String?
    ): File {
        if (!source.isDirectory) return source
        var current = source

        File(current, "User/Load/Textures").takeIf { it.exists() && it.isDirectory }?.let { current = it }
        File(current, "Load/Textures").takeIf { it.exists() && it.isDirectory }?.let { current = it }
        File(current, "Textures").takeIf { it.exists() && it.isDirectory }?.let { current = it }
        File(current, "textures").takeIf { it.exists() && it.isDirectory }?.let { current = it }

        val subDirs = current.listFiles()?.filter { it.isDirectory && !it.name.startsWith(".") } ?: emptyList()
        val matchingIdSubDir = subDirs.firstOrNull { sub ->
            val sName = sub.name.uppercase(Locale.ROOT)
            (gameId6 != null && sName == gameId6.uppercase(Locale.ROOT)) ||
                (gameId4 != null && sName == gameId4.uppercase(Locale.ROOT)) ||
                (gameId3 != null && (sName == gameId3.uppercase(Locale.ROOT) || (sName.length == 6 && sName.startsWith(gameId3.uppercase(Locale.ROOT))))) ||
                gameIdRegex6.matches(sName) || gameIdRegex3.matches(sName)
        }
        if (matchingIdSubDir != null) {
            return matchingIdSubDir
        }
        return current
    }

    private fun setDolphinGfxIniHiresTextures(userDir: File, enabled: Boolean) {
        try {
            val hiresStr = if (enabled) "True" else "False"
            val configDir = File(userDir, "Config")
            configDir.mkdirs()
            val gfxIni = File(configDir, "GFX.ini")
            if (!gfxIni.exists()) {
                gfxIni.writeText(
                    "[Settings]\n" +
                        "HiresTextures = $hiresStr\n" +
                        "CacheHiresTextures = False\n"
                )
            } else {
                var content = gfxIni.readText()
                var modified = false
                if (content.contains(Regex("(?m)^\\s*HiresTextures\\s*="))) {
                    val updated = content.replace(Regex("(?m)^(\\s*HiresTextures\\s*=).*$"), "$1 $hiresStr")
                    if (updated != content) {
                        content = updated
                        modified = true
                    }
                } else if (content.contains("[Settings]")) {
                    content = content.replace("[Settings]", "[Settings]\nHiresTextures = $hiresStr")
                    modified = true
                } else {
                    content += "\n[Settings]\nHiresTextures = $hiresStr\n"
                    modified = true
                }

                if (content.contains(Regex("(?m)^\\s*CacheHiresTextures\\s*="))) {
                    val updated = content.replace(Regex("(?m)^(\\s*CacheHiresTextures\\s*=).*$"), "$1 False")
                    if (updated != content) {
                        content = updated
                        modified = true
                    }
                } else if (content.contains("[Settings]")) {
                    content = content.replace("[Settings]", "[Settings]\nCacheHiresTextures = False")
                    modified = true
                } else {
                    content += "CacheHiresTextures = False\n"
                    modified = true
                }

                if (modified) {
                    gfxIni.writeText(content)
                }
            }
        } catch (_: Exception) {}
    }

    private fun linkTextureDirectory(sourceDir: File, destDir: File) {
        if (!sourceDir.exists() || !sourceDir.isDirectory) return
        try {
            destDir.parentFile?.mkdirs()

            // Si destDir ya es un symlink apuntando a la fuente, no hay nada que hacer
            try {
                val lstat = Os.lstat(destDir.absolutePath)
                if (android.system.OsConstants.S_ISLNK(lstat.st_mode)) {
                    val target = Os.readlink(destDir.absolutePath)
                    if (target == sourceDir.absolutePath || target == sourceDir.canonicalPath) {
                        return
                    }
                    destDir.delete()
                }
            } catch (_: Exception) {}

            if (destDir.exists() && destDir.isDirectory) {
                // Si ya existe como directorio pero está vacío, borrarlo para poder crear el symlink
                val list = destDir.list()
                if (list == null || list.isEmpty()) {
                    destDir.delete()
                } else {
                    // Ya existe con contenido (quizá copiado previamente), no tocar para no retrasar la carga
                    return
                }
            }

            // Crear symlink instantáneo a nivel de GameID
            try {
                Os.symlink(sourceDir.absolutePath, destDir.absolutePath)
                return
            } catch (e: Exception) {
                TelemetryLogger.log("GCHD", "Symlink directo falló (${e.message}), intentando enlaces individuales...")
            }

            // Si Os.symlink a nivel de directorio no está soportado en este almacenamiento,
            // enlazar los subarchivos/subcarpetas de primer nivel
            destDir.mkdirs()
            val children = sourceDir.listFiles() ?: return
            for (child in children) {
                val childDest = File(destDir, child.name)
                if (!childDest.exists()) {
                    try {
                        Os.symlink(child.absolutePath, childDest.absolutePath)
                    } catch (_: Exception) {
                        if (child.isDirectory) {
                            childDest.mkdirs()
                        } else {
                            try {
                                child.copyTo(childDest, overwrite = false)
                            } catch (_: Exception) {}
                        }
                    }
                }
            }
        } catch (e: Exception) {
            TelemetryLogger.logError("GCHD", "Error enlazando texturas HD a ${destDir.absolutePath}", e)
        }
    }

    private fun syncDirectoryIncremental(srcDir: File, dstDir: File) {
        dstDir.mkdirs()
        val children = srcDir.listFiles() ?: return
        for (child in children) {
            if (child.name.startsWith(".")) continue
            val target = File(dstDir, child.name)
            if (child.isDirectory) {
                syncDirectoryIncremental(child, target)
            } else if (child.isFile) {
                if (!target.exists() || target.length() != child.length()) {
                    try {
                        child.copyTo(target, overwrite = true)
                    } catch (_: Exception) {}
                }
            }
        }
    }

    // Diccionario de respaldo para títulos populares de Wii (en caso de formato .gcz sin cabecera en claro)
    private val knownWiiId3ByNormTitle = mapOf(
        "mariokartwii" to "RMC",
        "newsupermariobroswii" to "SMN",
        "supermariogalaxy" to "RMG",
        "supermariogalaxy2" to "SB4",
        "supersmashbrosbrawl" to "RSB",
        "thelegendofzeldatwilightprincess" to "RZD",
        "zeldatwilightprincess" to "RZD",
        "thelegendofzeldaskywardsword" to "SOU",
        "zeldaskywardsword" to "SOU",
        "donkeykongcountryreturns" to "SF8",
        "xenobladechronicles" to "SX4",
        "metroidprime3corruption" to "RM3",
        "metroidprimetrilogy" to "R3M",
        "metroidotherm" to "R3O",
        "kirbysreturntodreamland" to "SUK",
        "kirbysadventurewii" to "SUK",
        "kirbysepicyarn" to "RKE",
        "wariolandshakeit" to "RWL",
        "wariolandtheshakedimension" to "RWL",
        "superpapermario" to "R8P",
        "marioparty8" to "RM8",
        "marioparty9" to "SSQ",
        "mariostrikerscharged" to "R4Q",
        "mariostrikerschargedfootball" to "R4Q",
        "mariosportsmix" to "RMK",
        "mariosuperbaseball" to "RMY",
        "mariosupersluggers" to "RMY",
        "wiisports" to "RSP",
        "wiisportsresort" to "RZT",
        "wiiplay" to "RHA",
        "wiiparty" to "SUP",
        "animalcrossingcityfolk" to "RUU",
        "animalcrossingletsgotothecity" to "RUU",
        "punchout" to "R7P",
        "sinandpunishmentstarsuccessor" to "R2V",
        "soniccolors" to "SNC",
        "soniccolours" to "SNC",
        "sonicunleashed" to "RSV",
        "monsterhuntertri" to "RMH",
        "residentevil4" to "RB4",
        "residentevil4wiiedition" to "RB4",
        "residenteviltheumbrellachronicles" to "RBU",
        "residentevil2thedarksidechronicles" to "SBD",
        "residentevilendarksidechronicles" to "SBD",
        "muramasathedemonblade" to "RSF",
        "nomoreheroes" to "RNH",
        "nomoreheroes2desperatestruggle" to "RUY",
        "thelaststory" to "SLS",
        "pandorastower" to "SX3",
        "fireemblemradiantdawn" to "RFE",
        "tatsunokovscapcom" to "STK",
        "raymanorigins" to "SRO",
        "goldeneye007" to "SJB",
        "redsteel" to "RED",
        "redsteel2" to "RD2",
        "madworld" to "RZZ",
        "okami" to "ROW"
    )

    /**
     * Comprueba si un directorio soporta operaciones POSIX completas (creación, escritura RandomAccessFile "rw" y rename atómico)
     * necesarias para la NAND de Wii (`fst.bin`) y tarjetas de memoria de GameCube en Dolphin.
     */
    fun isDirectoryPosixWritableForDolphin(dir: File): Boolean {
        try {
            if (!dir.exists() && !dir.mkdirs()) return false
            if (!dir.isDirectory || !dir.canWrite()) return false
            val probe = File(dir, ".dolphin_posix_probe_${Thread.currentThread().id}")
            val probeRenamed = File(dir, ".dolphin_posix_probe_ren_${Thread.currentThread().id}")
            RandomAccessFile(probe, "rw").use { raf ->
                raf.writeInt(0x57494900)
                raf.fd.sync()
            }
            val renamed = probe.renameTo(probeRenamed)
            probe.delete()
            probeRenamed.delete()
            return renamed
        } catch (_: Exception) {
            return false
        }
    }

    // Garantiza que:
    // 1. La carpeta <sysDir>/dolphin-emu/Sys/ contiene todos los archivos de sistema oficiales de Dolphin
    //    (GC/, Wii/shared2/wc24/, GameSettings/, Shaders/, codehandler.bin, totaldb.dsy).
    // 2. La NAND de Wii (<saveDir>/User/Wii/) tiene creadas todas las carpetas del sistema, los archivos
    //    WiiConnect24 (shared2/wc24/) y la carpeta de datos del título actual (/title/00010000/<hex_id>/data)
    //    con permisos de lectura/escritura completos para evitar el error
    //    "Could not write to / read from Wii system memory".
    @Synchronized
    fun ensureDolphinSysAndWiiNandPrepared(
        context: Context,
        sysDirFile: File,
        saveDirFile: File,
        romFile: File?,
        romUri: Uri?,
        fallbackFileName: String?,
        isWii: Boolean,
        isTriforce: Boolean = false,
        triforceFolderUri: Uri? = null
    ) {
        try {
            // 1. Extraer assets/dolphin_sys.zip a <sysDirFile>/dolphin-emu/Sys/ si aún no está extraído
            val dolphinSysDir = File(sysDirFile, "dolphin-emu/Sys")
            val stampFile = File(dolphinSysDir, ".dolphin_sys_v2_ready")
            val wc24CheckFile = File(dolphinSysDir, "Wii/shared2/wc24/nwc24msg.cfg")
            val gcFontCheckFile = File(dolphinSysDir, "GC/font_western.bin")

            if (!stampFile.exists() || !wc24CheckFile.exists() || !gcFontCheckFile.exists()) {
                dolphinSysDir.mkdirs()
                context.assets.open("dolphin_sys.zip").buffered(64 * 1024).use { rawIn ->
                    ZipInputStream(rawIn).use { zis ->
                        var entry = zis.nextEntry
                        val buffer = ByteArray(32 * 1024)
                        while (entry != null) {
                            val outFile = File(dolphinSysDir, entry.name)
                            if (outFile.canonicalPath.startsWith(dolphinSysDir.canonicalPath)) {
                                if (entry.isDirectory) {
                                    outFile.mkdirs()
                                } else {
                                    outFile.parentFile?.mkdirs()
                                    outFile.outputStream().buffered(32 * 1024).use { out ->
                                        var len: Int
                                        while (zis.read(buffer).also { len = it } > 0) {
                                            out.write(buffer, 0, len)
                                        }
                                    }
                                }
                            }
                            zis.closeEntry()
                            entry = zis.nextEntry
                        }
                    }
                }
                stampFile.writeText("v2:${System.currentTimeMillis()}")
                TelemetryLogger.log("DOLPHIN_SYS", "✅ Extraído paquete de sistema Dolphin Sys en ${dolphinSysDir.absolutePath}")
            }

            // Enlazar o sincronizar también en <saveDirFile>/Sys por si alguna versión del núcleo consulta User/../Sys
            val altSysDir = File(sysDirFile, "Sys")
            if (!altSysDir.exists()) {
                try {
                    Os.symlink(dolphinSysDir.absolutePath, altSysDir.absolutePath)
                } catch (_: Exception) {}
            }

            // 2. Preparar estructura User/GC y User/Wii en todas las rutas de guardado candidatas
            val candidateUserDirs = listOf(
                File(saveDirFile, "User"),
                File(saveDirFile, "dolphin-emu/User"),
                File(sysDirFile, "dolphin-emu/User")
            ).distinctBy { it.absolutePath }

            // Resolver GameID de 6 o 4 caracteres del disco actual
            var discId6: String? = null
            if (romFile != null && romFile.exists()) {
                discId6 = readGameCubeDiscIdFromFile(romFile)
            }
            if (discId6 == null && romUri != null) {
                discId6 = readGameCubeDiscId(context, romUri, fallbackFileName)
            }
            val (rawHeaderId6, rawHeaderTitle) = readRawDiscHeaderId6AndTitle(context, romFile, romUri)
            if (discId6 == null && !rawHeaderId6.isNullOrBlank()) {
                discId6 = rawHeaderId6
            }
            val cleanName = fallbackFileName ?: romFile?.name ?: ""
            val normName = normalizeTitleForMatch(cleanName)
            val fallbackWiiId3 = knownWiiId3ByNormTitle.entries.firstOrNull { (k, _) ->
                normName == k || (normName.length >= 5 && (normName.contains(k) || k.contains(normName)))
            }?.value

            // Recopilar los códigos de 4 caracteres (ej. "RMCP", "RMCE", "RMCJ") cuyos directorios de guardado deben existir en la NAND
            val titleIds4 = linkedSetOf<String>()
            if (!discId6.isNullOrBlank() && discId6.length >= 4) {
                val id4 = discId6.take(4).uppercase(Locale.ROOT)
                titleIds4.add(id4)
                val id3 = discId6.take(3).uppercase(Locale.ROOT)
                titleIds4.add("${id3}E")
                titleIds4.add("${id3}P")
                titleIds4.add("${id3}J")
            }
            if (!fallbackWiiId3.isNullOrBlank() && fallbackWiiId3.length == 3) {
                titleIds4.add("${fallbackWiiId3}E")
                titleIds4.add("${fallbackWiiId3}P")
                titleIds4.add("${fallbackWiiId3}J")
                titleIds4.add("${fallbackWiiId3}X")
            }

            // Sincronizar las 3 BIOS regionales de GameCube (USA, EUR, JAP) en Sys/GC/<REG>/IPL.bin y User/GC/<REG>/IPL.bin
            val gcRegions = listOf("USA", "EUR", "JAP")
            val regionSourceFiles = mutableMapOf<String, File>()
            for (reg in gcRegions) {
                val candidates = listOf(
                    File(sysDirFile, "GC/$reg/IPL.bin"),
                    File(sysDirFile, "IPL_$reg.bin"),
                    File(sysDirFile, "ipl_${reg.lowercase(Locale.ROOT)}.bin"),
                    File(dolphinSysDir, "GC/$reg/IPL.bin")
                )
                val found = candidates.firstOrNull { it.exists() && it.length() == 2097152L }
                if (found != null) {
                    regionSourceFiles[reg] = found
                    val sysTarget = File(dolphinSysDir, "GC/$reg/IPL.bin")
                    if (!sysTarget.exists() || sysTarget.length() != 2097152L) {
                        try {
                            sysTarget.parentFile?.mkdirs()
                            found.copyTo(sysTarget, overwrite = true)
                            sysTarget.setReadable(true, false)
                        } catch (_: Exception) {}
                    }
                }
            }

            for (userDir in candidateUserDirs) {
                // Directorios base de GameCube (Memory Card / SRAM)
                File(userDir, "GC/USA/Card A").mkdirs()
                File(userDir, "GC/EUR/Card A").mkdirs()
                File(userDir, "GC/JAP/Card A").mkdirs()
                File(userDir, "Config").mkdirs()
                File(userDir, "GameSettings").mkdirs()
                File(userDir, "Triforce").mkdirs()
                File(userDir, "StateSaves").mkdirs()

                // Asegurar BIOS IPL.bin de cada región en User/GC/<REG>/IPL.bin
                for ((reg, srcIpl) in regionSourceFiles) {
                    val userIplTarget = File(userDir, "GC/$reg/IPL.bin")
                    if (!userIplTarget.exists() || userIplTarget.length() != 2097152L) {
                        try {
                            userIplTarget.parentFile?.mkdirs()
                            srcIpl.copyTo(userIplTarget, overwrite = true)
                            userIplTarget.setReadable(true, false)
                        } catch (_: Exception) {}
                    }
                }

                // Sincronizar segaboot.gcm y archivos NVRAM/DIMM de Sega Triforce (tribackup_*.bin, tridimm_*.bin, etc.)
                val triforceFileSources = LinkedHashSet<File>()
                listOf(
                    File(sysDirFile, "Triforce"),
                    File(sysDirFile, "triforce"),
                    File(dolphinSysDir, "Triforce"),
                    sysDirFile
                ).forEach { dir ->
                    if (dir.exists() && dir.isDirectory) {
                        dir.listFiles()?.forEach { f ->
                            val low = f.name.lowercase(Locale.ROOT)
                            if (f.isFile && f.length() > 0L && (
                                low == "segaboot.gcm" || low == "segaboot.bin" ||
                                    low.startsWith("tribackup") || low.startsWith("tridimm") ||
                                    low.startsWith("tricard") || low == "triextra.bin" ||
                                    low == "trinetcfg.bin" || low == "trinetctrl.bin" ||
                                    (low.startsWith("backup_") && low.endsWith(".bin"))
                                )
                            ) {
                                triforceFileSources.add(f)
                            }
                        }
                    }
                }
                SystemPathResolver.getRomDirectory(context, "triforce", autoCreate = false)?.let { tfRomDir ->
                    val candidateTfDirs = mutableListOf(tfRomDir, File(tfRomDir, "Triforce"))
                    tfRomDir.listFiles()?.filter { it.isDirectory && (it.name.contains("Triforce", true) || it.name.contains("Dolphin", true)) }?.forEach { sub ->
                        candidateTfDirs.add(sub)
                        candidateTfDirs.add(File(sub, "Triforce"))
                    }
                    for (cDir in candidateTfDirs) {
                        if (cDir.exists() && cDir.isDirectory) {
                            cDir.listFiles()?.forEach { f ->
                                val low = f.name.lowercase(Locale.ROOT)
                                if (f.isFile && f.length() > 0L && (
                                    low == "segaboot.gcm" || low == "segaboot.bin" ||
                                        low.startsWith("tribackup") || low.startsWith("tridimm") ||
                                        low.startsWith("tricard") || low == "triextra.bin" ||
                                        low == "trinetcfg.bin" || low == "trinetctrl.bin" ||
                                        (low.startsWith("backup_") && low.endsWith(".bin"))
                                    )
                                ) {
                                    triforceFileSources.add(f)
                                }
                            }
                        }
                    }
                }
                for (srcFile in triforceFileSources) {
                    val destName = if (srcFile.name.equals("segaboot.bin", ignoreCase = true) || srcFile.name.equals("segaboot.gcm", ignoreCase = true)) {
                        "segaboot.gcm"
                    } else {
                        srcFile.name
                    }
                    for (tfTarget in listOf(File(dolphinSysDir, "Triforce/$destName"), File(userDir, "Triforce/$destName"))) {
                        if (!tfTarget.exists() || tfTarget.length() == 0L) {
                            try {
                                tfTarget.parentFile?.mkdirs()
                                srcFile.copyTo(tfTarget, overwrite = true)
                                tfTarget.setReadable(true, false)
                                tfTarget.setWritable(true, false)
                            } catch (_: Exception) {}
                        }
                    }
                }

                // Configurar Dolphin.ini para activar CheatsEnabled y periféricos AM-Baseboard en Triforce
                configureDolphinIniForTriforce(userDir, isTriforce)

                // Directorios base de la NAND de Wii (solo cuando se lanza un juego de Wii)
                if (isWii) {
                    val wiiRoot = File(userDir, "Wii")
                    val requiredNandDirs = listOf(
                        "import",
                        "meta",
                        "shared1",
                        "shared2",
                        "shared2/sys",
                        "shared2/wc24",
                        "shared2/wc24/mbox",
                        "sys",
                        "ticket",
                        "ticket/00010000",
                        "ticket/00010001",
                        "ticket/00010004",
                        "title",
                        "title/00000001/00000002/content",
                        "title/00000001/00000002/data",
                        "title/00010000",
                        "title/00010001",
                        "title/00010004",
                        "tmp"
                    )
                    for (rel in requiredNandDirs) {
                        val d = File(wiiRoot, rel)
                        d.mkdirs()
                        d.setReadable(true, false)
                        d.setWritable(true, false)
                    }

                    // Copiar los archivos WiiConnect24 (nwc24msg.cfg, nwc24dl.bin, misc.bin, mbox/*) de Sys/Wii/ a User/Wii/
                    val sysWiiDir = File(dolphinSysDir, "Wii")
                    if (sysWiiDir.exists() && sysWiiDir.isDirectory) {
                        syncDirectoryIncremental(sysWiiDir, wiiRoot)
                    }

                    // Pre-crear las carpetas de guardado en la NAND para el título actual:
                    // /title/00010000/<hex_id_4>/data y /content
                    for (id4 in titleIds4) {
                        if (id4.length == 4) {
                            val hexId4 = id4.toByteArray(Charsets.US_ASCII).joinToString("") { b ->
                                String.format(Locale.ROOT, "%02x", b.toInt() and 0xFF)
                            }
                            for (highTitle in listOf("00010000", "00010004", "00010001")) {
                                val titleDir = File(wiiRoot, "title/$highTitle/$hexId4")
                                val dataDir = File(titleDir, "data")
                                val contentDir = File(titleDir, "content")
                                dataDir.mkdirs()
                                contentDir.mkdirs()
                                titleDir.setReadable(true, false)
                                titleDir.setWritable(true, false)
                                dataDir.setReadable(true, false)
                                dataDir.setWritable(true, false)
                                contentDir.setReadable(true, false)
                                contentDir.setWritable(true, false)
                            }
                        }
                    }

                    // Eliminar fst.bin obsoleto para que el HostFileSystem de Dolphin regenere la tabla FST en RAM
                    // otorgando permisos {ReadWrite, ReadWrite, ReadWrite} a todos los directorios y partidas existentes en User/Wii/
                    wiiRoot.listFiles()?.forEach { f ->
                        if (f.isFile && (f.name == "fst.bin" || f.name.startsWith("fst.bin."))) {
                            try { f.delete() } catch (_: Exception) {}
                        }
                    }
                }
            }

            // 3. Instalar y habilitar parches GameSettings / Triforce (.ini) para evitar bloqueos de cámara,
            //    red (Link Check), tarjeta y motor en juegos de Sega Triforce, y sincronizar archivos .ini del usuario
            installAndEnableTriforceGameSettings(
                context = context,
                dolphinSysDir = dolphinSysDir,
                sysDirFile = sysDirFile,
                saveDirFile = saveDirFile,
                candidateUserDirs = candidateUserDirs,
                triforceFolderUri = triforceFolderUri,
                romFile = romFile,
                discId6 = discId6,
                rawHeaderId6 = rawHeaderId6,
                rawHeaderTitle = rawHeaderTitle,
                cleanName = cleanName,
                isTriforce = isTriforce
            )

            if (isWii) {
                val loggedId = discId6 ?: fallbackWiiId3 ?: "AUTO"
                TelemetryLogger.log("WII_NAND", "✅ Memoria NAND de Wii verificada para '$cleanName' (ID: $loggedId) en ${File(saveDirFile, "User/Wii").absolutePath}")
            }
        } catch (e: Exception) {
            TelemetryLogger.logError("WII_NAND", "Error preparando Dolphin Sys / NAND de Wii: ${e.message}", e)
        }
    }

    private fun readRawDiscHeaderId6AndTitle(
        context: Context,
        romFile: File?,
        romUri: Uri?
    ): Pair<String?, String?> {
        try {
            val header = ByteArray(1024)
            var read = 0
            if (romFile != null && romFile.exists() && romFile.length() > 128L) {
                RandomAccessFile(romFile, "r").use { raf ->
                    read = raf.read(header)
                    if (read >= 4 &&
                        header[0] == 'C'.code.toByte() && header[1] == 'I'.code.toByte() &&
                        header[2] == 'S'.code.toByte() && header[3] == 'O'.code.toByte() &&
                        romFile.length() >= 0x8060L
                    ) {
                        raf.seek(0x8000L)
                        read = raf.read(header)
                    }
                }
            } else if (romUri != null) {
                context.contentResolver.openInputStream(romUri)?.use { stream ->
                    while (read < header.size) {
                        val r = stream.read(header, read, header.size - read)
                        if (r <= 0) break
                        read += r
                    }
                }
            }
            if (read >= 0x60) {
                val isRvzOrWia = (header[0] == 'R'.code.toByte() && header[1] == 'V'.code.toByte() && header[2] == 'Z'.code.toByte()) ||
                    (header[0] == 'W'.code.toByte() && header[1] == 'I'.code.toByte() && header[2] == 'A'.code.toByte())
                val baseOff = if (isRvzOrWia) 0x58 else 0x00
                if (read >= baseOff + 0x60) {
                    val rawId = String(header, baseOff, 6, Charsets.US_ASCII)
                        .trim()
                        .uppercase(Locale.ROOT)
                        .takeIf { id -> id.length == 6 && id.all { it in 'A'..'Z' || it in '0'..'9' || it == '_' } }
                    val rawTitle = String(header, baseOff + 0x20, 0x40, Charsets.US_ASCII)
                        .takeWhile { it.code in 32..126 }
                        .trim()
                    return Pair(rawId, rawTitle)
                }
            }
        } catch (_: Exception) {}
        return Pair(null, null)
    }

    private fun configureDolphinIniForTriforce(userDir: File, isTriforce: Boolean) {
        try {
            val configDir = File(userDir, "Config").apply { mkdirs() }
            val dolphinIni = File(configDir, "Dolphin.ini")
            val siDevice0 = if (isTriforce) "11" else "6"
            val slotA = if (isTriforce) "11" else "8"
            val serialPort1 = if (isTriforce) "6" else "255"

            if (!dolphinIni.exists()) {
                if (isTriforce) {
                    dolphinIni.writeText(
                        "[Core]\n" +
                            "CheatsEnabled = True\n" +
                            "FPRF = True\n" +
                            "SIDevice0 = $siDevice0\n" +
                            "SIDevice1 = 6\n" +
                            "SlotA = $slotA\n" +
                            "SerialPort1 = $serialPort1\n"
                    )
                }
                return
            }

            var content = dolphinIni.readText()
            if (!content.contains("[Core]")) {
                content += "\n[Core]\nCheatsEnabled = True\n"
            }

            fun upsertCoreKey(key: String, value: String) {
                val regex = Regex("(?m)^(\\s*${Regex.escape(key)}\\s*=).*$")
                content = if (content.contains(regex)) {
                    content.replace(regex, "$1 $value")
                } else {
                    content.replace("[Core]", "[Core]\n$key = $value")
                }
            }

            upsertCoreKey("CheatsEnabled", "True")
            if (isTriforce) {
                upsertCoreKey("FPRF", "True")
                upsertCoreKey("SIDevice0", siDevice0)
                upsertCoreKey("SlotA", slotA)
                upsertCoreKey("SerialPort1", serialPort1)
            } else if (content.contains(Regex("(?m)^\\s*SIDevice0\\s*=\\s*11\\b"))) {
                upsertCoreKey("SIDevice0", "6")
                upsertCoreKey("SlotA", "8")
                upsertCoreKey("SerialPort1", "255")
            }
            dolphinIni.writeText(content)
        } catch (_: Exception) {}
    }

    /**
     * Asegura que cualquier parche de arranque/cámara/red/criptografía en un archivo .ini de Dolphin
     * tenga su correspondiente entrada en [OnFrame_Enabled] y [ActionReplay_Enabled].
     */
    private fun ensureIniPatchesEnabled(rawIni: String): String {
        val lines = rawIni.replace("\r\n", "\n").lines()
        val onFrameNames = mutableListOf<String>()
        val onFrameEnabledNames = mutableSetOf<String>()
        val arNames = mutableListOf<String>()
        val arEnabledNames = mutableSetOf<String>()

        var currentSection = ""
        for (line in lines) {
            val trimmed = line.trim()
            if (trimmed.startsWith("[") && trimmed.endsWith("]")) {
                currentSection = trimmed.substring(1, trimmed.length - 1).trim().lowercase(Locale.ROOT)
                continue
            }
            if (trimmed.startsWith("$") && trimmed.length > 1) {
                val patchName = trimmed.substring(1).trim()
                when (currentSection) {
                    "onframe" -> onFrameNames.add(patchName)
                    "onframe_enabled" -> onFrameEnabledNames.add(patchName)
                    "actionreplay" -> arNames.add(patchName)
                    "actionreplay_enabled" -> arEnabledNames.add(patchName)
                }
            }
        }

        val autoEnableKeywords = listOf(
            "skip boot", "boot check", "skip link", "link check",
            "camera", "disable crypto", "crypto", "loop fix", "loop",
            "motor", "seat", "card", "bypass", "check", "fix"
        )

        fun shouldAutoEnable(name: String): Boolean {
            val lower = name.lowercase(Locale.ROOT)
            if (lower.contains("1 lap") || lower.contains("widescreen") || lower.contains("countdown")) return false
            return autoEnableKeywords.any { lower.contains(it) }
        }

        val missingOnFrame = onFrameNames.filter { it !in onFrameEnabledNames && shouldAutoEnable(it) }
        val missingAr = arNames.filter { it !in arEnabledNames && shouldAutoEnable(it) }

        var result = rawIni.replace("\r\n", "\n")
        if (!result.contains("[Core]")) {
            result = "[Core]\nFPRF = True\nCheatsEnabled = True\n\n$result"
        }
        if (missingOnFrame.isNotEmpty()) {
            if (result.contains("[OnFrame_Enabled]")) {
                val addBlock = missingOnFrame.joinToString("\n") { "\$$it" }
                result = result.replace("[OnFrame_Enabled]", "[OnFrame_Enabled]\n$addBlock")
            } else {
                val addBlock = missingOnFrame.joinToString("\n") { "\$$it" }
                result = result.trimEnd() + "\n\n[OnFrame_Enabled]\n$addBlock\n"
            }
        }
        if (missingAr.isNotEmpty()) {
            if (result.contains("[ActionReplay_Enabled]")) {
                val addBlock = missingAr.joinToString("\n") { "\$$it" }
                result = result.replace("[ActionReplay_Enabled]", "[ActionReplay_Enabled]\n$addBlock")
            } else {
                val addBlock = missingAr.joinToString("\n") { "\$$it" }
                result = result.trimEnd() + "\n\n[ActionReplay_Enabled]\n$addBlock\n"
            }
        }
        return result
    }

    private fun installAndEnableTriforceGameSettings(
        context: Context,
        dolphinSysDir: File,
        sysDirFile: File,
        saveDirFile: File,
        candidateUserDirs: List<File>,
        triforceFolderUri: Uri?,
        romFile: File?,
        discId6: String?,
        rawHeaderId6: String?,
        rawHeaderTitle: String?,
        cleanName: String,
        isTriforce: Boolean
    ) {
        try {
            // 1. Plantillas INI pre-activadas para todos los títulos de Sega Triforce:
            // Mario Kart Arcade GP 2 (US / Export - MK2100-4-NA-MPRO-A36): salta CAMERA CHECKING y LINK CHECK
            val mkagp2UsIni = """
                # Mario Kart Arcade GP 2 (US / Export - MK2100-4-NA-MPRO-A36)
                [Core]
                FPRF = True
                CheatsEnabled = True

                [OnFrame]
                ${'$'}Skip Boot Check
                0x8002E858:dword:0x60000000
                ${'$'}Skip Link Check
                0x8002EB6C:dword:0x60000000
                ${'$'}(2007/02/07 02:47:24) Skip Boot Check [mamefan2018]
                0x8002E858:dword:0x60000000
                ${'$'}(2007/02/07 02:47:24) Skip Link Check [mamefan2018]
                0x8002EB6C:dword:0x60000000

                [OnFrame_Enabled]
                ${'$'}Skip Boot Check
                ${'$'}Skip Link Check
                ${'$'}(2007/02/07 02:47:24) Skip Boot Check [mamefan2018]
                ${'$'}(2007/02/07 02:47:24) Skip Link Check [mamefan2018]

                [ActionReplay]
                ${'$'}Skip Boot Check
                0402E858 60000000
                ${'$'}Skip Link Check
                0402EB6C 60000000
                ${'$'}(2007/02/07 02:47:24) Skip Boot Check [mamefan2018]
                0402E858 60000000
                ${'$'}(2007/02/07 02:47:24) Skip Link Check [mamefan2018]
                0402EB6C 60000000

                [ActionReplay_Enabled]
                ${'$'}Skip Boot Check
                ${'$'}Skip Link Check
                ${'$'}(2007/02/07 02:47:24) Skip Boot Check [mamefan2018]
                ${'$'}(2007/02/07 02:47:24) Skip Link Check [mamefan2018]
            """.trimIndent() + "\n"

            // Mario Kart Arcade GP 2 (Japan - NTSC-J): salta CAMERA CHECKING y LINK CHECK
            val mkagp2JpIni = """
                # Mario Kart Arcade GP 2 (Japan)
                [Core]
                FPRF = True
                CheatsEnabled = True

                [OnFrame]
                ${'$'}Skip Boot Check
                0x8002E8B8:dword:0x60000000
                ${'$'}Skip Link Check
                0x8002EBCC:dword:0x60000000
                ${'$'}(2007/02/06 20:29:25) Skip Boot Check [mamefan2018]
                0x8002E8B8:dword:0x60000000
                ${'$'}(2007/02/06 20:29:25) Skip Link Check [mamefan2018]
                0x8002EBCC:dword:0x60000000

                [OnFrame_Enabled]
                ${'$'}Skip Boot Check
                ${'$'}Skip Link Check
                ${'$'}(2007/02/06 20:29:25) Skip Boot Check [mamefan2018]
                ${'$'}(2007/02/06 20:29:25) Skip Link Check [mamefan2018]

                [ActionReplay]
                ${'$'}Skip Boot Check
                0402E8B8 60000000
                ${'$'}Skip Link Check
                0402EBCC 60000000
                ${'$'}(2007/02/06 20:29:25) Skip Boot Check [mamefan2018]
                0402E8B8 60000000
                ${'$'}(2007/02/06 20:29:25) Skip Link Check [mamefan2018]
                0402EBCC 60000000

                [ActionReplay_Enabled]
                ${'$'}Skip Boot Check
                ${'$'}Skip Link Check
                ${'$'}(2007/02/06 20:29:25) Skip Boot Check [mamefan2018]
                ${'$'}(2007/02/06 20:29:25) Skip Link Check [mamefan2018]
            """.trimIndent() + "\n"

            // Mario Kart Arcade GP 1 (US / Export - GKPJ6E / SBKP): salta Boot Check (Cámara) y Link Check en Dolphin Triforce oficial
            val mkagp1UsIni = """
                # GKPJ6E - Mario Kart Arcade GP (US / Export)
                [Core]
                FPRF = True
                CheatsEnabled = True

                [OnFrame]
                ${'$'}Skip Boot Check
                0x800320FC:dword:0x60000000
                ${'$'}Skip Link Check
                0x80032410:dword:0x60000000
                ${'$'}(2005/12/01) Skip Boot Check [mamefan2018]
                0x800320FC:dword:0x60000000
                ${'$'}(2005/12/01) Skip Link Check [mamefan2018]
                0x80032410:dword:0x60000000

                [OnFrame_Enabled]
                ${'$'}Skip Boot Check
                ${'$'}Skip Link Check
                ${'$'}(2005/12/01) Skip Boot Check [mamefan2018]
                ${'$'}(2005/12/01) Skip Link Check [mamefan2018]

                [ActionReplay]
                ${'$'}Skip Boot Check
                040320FC 60000000
                ${'$'}Skip Link Check
                04032410 60000000
                ${'$'}(2005/12/01) Skip Boot Check [mamefan2018]
                040320FC 60000000
                ${'$'}(2005/12/01) Skip Link Check [mamefan2018]
                04032410 60000000

                [ActionReplay_Enabled]
                ${'$'}Skip Boot Check
                ${'$'}Skip Link Check
                ${'$'}(2005/12/01) Skip Boot Check [mamefan2018]
                ${'$'}(2005/12/01) Skip Link Check [mamefan2018]

                [Gecko]
                ${'$'}Skip Boot Check
                040320FC 60000000
                ${'$'}Skip Link Check
                04032410 60000000

                [Gecko_Enabled]
                ${'$'}Skip Boot Check
                ${'$'}Skip Link Check
            """.trimIndent() + "\n"

            // Mario Kart Arcade GP 1 (Japan - GKPJ6E JP): salta Boot Check y Link Check
            val mkagp1JpIni = """
                # GKPJ6E - Mario Kart Arcade GP (Japan)
                [Core]
                FPRF = True
                CheatsEnabled = True

                [OnFrame]
                ${'$'}Skip Boot Check
                0x800253A0:dword:0x60000000
                ${'$'}Skip Link Check
                0x800256A0:dword:0x60000000
                ${'$'}Skip Boot Check (Rev B)
                0x800320FC:dword:0x60000000
                ${'$'}Skip Link Check (Rev B)
                0x80032410:dword:0x60000000

                [OnFrame_Enabled]
                ${'$'}Skip Boot Check
                ${'$'}Skip Link Check
                ${'$'}Skip Boot Check (Rev B)
                ${'$'}Skip Link Check (Rev B)

                [ActionReplay]
                ${'$'}Skip Boot Check
                040253A0 60000000
                ${'$'}Skip Link Check
                040256A0 60000000
                ${'$'}Skip Boot Check (Rev B)
                040320FC 60000000
                ${'$'}Skip Link Check (Rev B)
                04032410 60000000

                [ActionReplay_Enabled]
                ${'$'}Skip Boot Check
                ${'$'}Skip Link Check
                ${'$'}Skip Boot Check (Rev B)
                ${'$'}Skip Link Check (Rev B)
            """.trimIndent() + "\n"

            // F-Zero AX (SBGG, GGGE6E, GFZJ8P)
            val fzeroAxIni = """
                # F-Zero AX (SBGG / GGGE6E / GFZJ8P)
                [Core]
                FPRF = True
                CPUThread = True
                CheatsEnabled = True

                [OnFrame]
                ${'$'}Disable Motor Setup (Rev. D)
                0x8024E034:dword:0x80180D5C
                0x8024E038:dword:0x80180BC0
                ${'$'}Disable Motor Setup (Rev. E)
                0x8024E4B4:dword:0x801812E8
                0x8024E4B8:dword:0x8018114C

                [OnFrame_Enabled]
                ${'$'}Disable Motor Setup (Rev. E)

                [OnFrame_Disabled]
                ${'$'}Disable Motor Setup (Rev. D)
            """.trimIndent() + "\n"

            // F-Zero AX Monster Ride (SBHA, GHAE6E, GHAJ6E)
            val fzeroAxMonsterIni = """
                # F-Zero AX Monster Ride (SBHA / GHAE6E)
                [Core]
                FPRF = True
                CPUThread = True
                CheatsEnabled = True

                [OnFrame]
                ${'$'}Disable Motor Setup
                0x8023A0F4:dword:0x8016B4EC
                0x8023A0F8:dword:0x8016B350

                [OnFrame_Enabled]
                ${'$'}Disable Motor Setup

                [ActionReplay]
                ${'$'}Disable Motor Setup
                0423A0F4 8016B4EC
                0423A0F8 8016B350

                [ActionReplay_Enabled]
                ${'$'}Disable Motor Setup
            """.trimIndent() + "\n"

            // Virtua Striker 2002 / 3 Ver. 2002 / 4 / Ver. 2006 & Gekitou Pro Yakyuu
            val virtuaStrikerIni = """
                # Virtua Striker Series (Sega Triforce)
                [Core]
                FPRF = True
                CPUThread = False
                CheatsEnabled = True
            """.trimIndent() + "\n"

            val builtInInis = linkedMapOf(
                // Mario Kart Arcade GP 2 (US)
                "GNLE82.ini" to mkagp2UsIni,
                "GNLE01.ini" to mkagp2UsIni,
                "GNLE6E.ini" to mkagp2UsIni,
                "GGPE02.ini" to mkagp2UsIni,
                "GGPP02.ini" to mkagp2UsIni,
                "SBLE.ini" to mkagp2UsIni,
                "SBLE01.ini" to mkagp2UsIni,
                "SBLE82.ini" to mkagp2UsIni,
                "SBNL.ini" to mkagp2UsIni,
                "SBNLE01.ini" to mkagp2UsIni,
                "SBNL01.ini" to mkagp2UsIni,
                "SBNL82.ini" to mkagp2UsIni,
                "REL2AB.ini" to mkagp2UsIni,
                // Mario Kart Arcade GP 2 (JP)
                "GNLJ82.ini" to mkagp2JpIni,
                "GNLJ01.ini" to mkagp2JpIni,
                "GNLJ6E.ini" to mkagp2JpIni,
                "GGPJ02.ini" to mkagp2JpIni,
                "SBLJ.ini" to mkagp2JpIni,
                "SBLJ01.ini" to mkagp2JpIni,
                "SBLJ82.ini" to mkagp2JpIni,
                "SBNLJ01.ini" to mkagp2JpIni,
                // Mario Kart Arcade GP 1 (US / Export - Dolphin lo identifica como GKPJ6E / SBKP)
                "GKPJ6E.ini" to mkagp1UsIni,
                "GKPE6E.ini" to mkagp1UsIni,
                "GKPP6E.ini" to mkagp1UsIni,
                "GKPJ82.ini" to mkagp1UsIni,
                "GKPE82.ini" to mkagp1UsIni,
                "GKPJ01.ini" to mkagp1UsIni,
                "GKPE01.ini" to mkagp1UsIni,
                "GKP.ini" to mkagp1UsIni,
                "GGPE01.ini" to mkagp1UsIni,
                "GGPP01.ini" to mkagp1UsIni,
                "GGP.ini" to mkagp1UsIni,
                "SBKP.ini" to mkagp1UsIni,
                "SBKP01.ini" to mkagp1UsIni,
                "SBKP6E.ini" to mkagp1UsIni,
                "SBKE.ini" to mkagp1UsIni,
                "SBKE01.ini" to mkagp1UsIni,
                "MKAGP1.ini" to mkagp1UsIni,
                // Mario Kart Arcade GP 1 (JP)
                "GGPJ01.ini" to mkagp1JpIni,
                "SBKJ.ini" to mkagp1JpIni,
                "SBKJ01.ini" to mkagp1JpIni,
                // F-Zero AX (SBGG / GGGE6E)
                "GGGE6E.ini" to fzeroAxIni,
                "GGGJ6E.ini" to fzeroAxIni,
                "GGGP6E.ini" to fzeroAxIni,
                "GGG.ini" to fzeroAxIni,
                "GFZJ8P.ini" to fzeroAxIni,
                "GFZE8P.ini" to fzeroAxIni,
                "GFZP8P.ini" to fzeroAxIni,
                "SBGG.ini" to fzeroAxIni,
                "SBGG01.ini" to fzeroAxIni,
                "SBGG8P.ini" to fzeroAxIni,
                "SBGG6E.ini" to fzeroAxIni,
                // F-Zero AX Monster Ride (SBHA / GHAE6E)
                "GHAE6E.ini" to fzeroAxMonsterIni,
                "GHAJ6E.ini" to fzeroAxMonsterIni,
                "GHAP6E.ini" to fzeroAxMonsterIni,
                "GHA.ini" to fzeroAxMonsterIni,
                "SBHA.ini" to fzeroAxMonsterIni,
                "SBHA01.ini" to fzeroAxMonsterIni,
                "SBHA6E.ini" to fzeroAxMonsterIni,
                // Virtua Striker & otros Triforce
                "GVSJ8P.ini" to virtuaStrikerIni,
                "GVSE8P.ini" to virtuaStrikerIni,
                "GVSP8P.ini" to virtuaStrikerIni,
                "GEYJ6E.ini" to virtuaStrikerIni,
                "GEYP6E.ini" to virtuaStrikerIni,
                "GHZW6E.ini" to virtuaStrikerIni,
                "GHZJ6E.ini" to virtuaStrikerIni,
                "GLKJ6E.ini" to virtuaStrikerIni,
                "GLKE6E.ini" to virtuaStrikerIni,
                "SBEY.ini" to virtuaStrikerIni,
                "SBEY01.ini" to virtuaStrikerIni,
                "SBVS.ini" to virtuaStrikerIni,
                "SBHZ.ini" to virtuaStrikerIni,
                "SBHZ01.ini" to virtuaStrikerIni,
                "SBLK.ini" to virtuaStrikerIni,
                "SBLK01.ini" to virtuaStrikerIni,
                "GKYJ8P.ini" to virtuaStrikerIni,
                "GLGJ8P.ini" to virtuaStrikerIni
            )

            // Si estamos lanzando un juego de Triforce ahora mismo, detectar cuál es y mapear también su ID real de cabecera
            val combinedTitleCheck = "${cleanName.lowercase(Locale.ROOT)} ${(rawHeaderTitle ?: "").lowercase(Locale.ROOT)}"
            val normCombined = normalizeTitleForMatch(combinedTitleCheck)
            val isJpRom = combinedTitleCheck.contains("japan") ||
                combinedTitleCheck.contains("(jp") ||
                combinedTitleCheck.contains("(j)") ||
                combinedTitleCheck.contains("_jp")

            val isMk2 = normCombined.contains("mariokartarcadegp2") ||
                normCombined.contains("mariokartgp2") ||
                normCombined.contains("mkartagp2") ||
                normCombined.contains("mkartag2") ||
                normCombined.contains("mkagp2") ||
                normCombined.contains("mkgp2") ||
                normCombined.contains("mk2100") ||
                combinedTitleCheck.contains("gp 2") ||
                combinedTitleCheck.contains("gp2") ||
                discId6?.startsWith("GNL", ignoreCase = true) == true ||
                discId6?.startsWith("SBL", ignoreCase = true) == true ||
                discId6?.startsWith("SBNL", ignoreCase = true) == true ||
                discId6?.equals("GGPE02", ignoreCase = true) == true ||
                discId6?.equals("GGPJ02", ignoreCase = true) == true

            val isMk1 = !isMk2 && (
                normCombined.contains("mariokartarcadegp") ||
                    normCombined.contains("mariokartgp") ||
                    normCombined.contains("mkartagp") ||
                    normCombined.contains("mkagp") ||
                    normCombined.contains("mkgp") ||
                    normCombined.contains("mk1100") ||
                    discId6?.startsWith("GKP", ignoreCase = true) == true ||
                    discId6?.startsWith("GGP", ignoreCase = true) == true ||
                    discId6?.startsWith("SBK", ignoreCase = true) == true ||
                    rawHeaderId6?.startsWith("MKAGP", ignoreCase = true) == true
                )

            val isFzeroAxMonster = normCombined.contains("monsterride") ||
                normCombined.contains("fzeroaxm") ||
                discId6?.startsWith("SBHA", ignoreCase = true) == true ||
                discId6?.startsWith("GHA", ignoreCase = true) == true

            val isFzeroAx = !isFzeroAxMonster && (
                normCombined.contains("fzeroax") ||
                    discId6?.startsWith("SBGG", ignoreCase = true) == true ||
                    discId6?.startsWith("GGG", ignoreCase = true) == true ||
                    discId6?.equals("GFZJ8P", ignoreCase = true) == true
                )

            val dynamicActiveIniContent = when {
                isMk2 -> if (isJpRom) mkagp2JpIni else mkagp2UsIni
                isMk1 -> if (isJpRom) mkagp1JpIni else mkagp1UsIni
                isFzeroAxMonster -> fzeroAxMonsterIni
                isFzeroAx -> fzeroAxIni
                isTriforce -> virtuaStrikerIni
                else -> null
            }

            val activeGameSpecificInis = linkedMapOf<String, String>()
            if (dynamicActiveIniContent != null) {
                if (isMk2 || isMk1) {
                    activeGameSpecificInis["RELSAB.ini"] = dynamicActiveIniContent
                    activeGameSpecificInis["RELS.ini"] = dynamicActiveIniContent
                    activeGameSpecificInis["REL.ini"] = dynamicActiveIniContent
                    activeGameSpecificInis["GNL.ini"] = if (isMk2) dynamicActiveIniContent else mkagp2UsIni
                    if (isMk1) {
                        activeGameSpecificInis["GKPJ6E.ini"] = dynamicActiveIniContent
                        activeGameSpecificInis["GKPE6E.ini"] = dynamicActiveIniContent
                        activeGameSpecificInis["GKPP6E.ini"] = dynamicActiveIniContent
                        activeGameSpecificInis["GKPJ82.ini"] = dynamicActiveIniContent
                        activeGameSpecificInis["GKPE82.ini"] = dynamicActiveIniContent
                        activeGameSpecificInis["GKP.ini"] = dynamicActiveIniContent
                        activeGameSpecificInis["GGPE01.ini"] = dynamicActiveIniContent
                        activeGameSpecificInis["GGPP01.ini"] = dynamicActiveIniContent
                        activeGameSpecificInis["GGP.ini"] = dynamicActiveIniContent
                        activeGameSpecificInis["SBKP.ini"] = dynamicActiveIniContent
                        activeGameSpecificInis["SBKP01.ini"] = dynamicActiveIniContent
                        activeGameSpecificInis["SBKP6E.ini"] = dynamicActiveIniContent
                        activeGameSpecificInis["SBKE.ini"] = dynamicActiveIniContent
                        activeGameSpecificInis["SBKE01.ini"] = dynamicActiveIniContent
                        activeGameSpecificInis["MKAGP1.ini"] = dynamicActiveIniContent
                    }
                }
                for (idCandidate in listOfNotNull(discId6, rawHeaderId6)) {
                    val cleanId = idCandidate.trim().uppercase(Locale.ROOT)
                    if (cleanId.length >= 3) {
                        activeGameSpecificInis["$cleanId.ini"] = dynamicActiveIniContent
                        if (cleanId.length >= 4) {
                            activeGameSpecificInis["${cleanId.take(4)}.ini"] = dynamicActiveIniContent
                        }
                        if (isTriforce) {
                            activeGameSpecificInis["${cleanId.take(3)}.ini"] = dynamicActiveIniContent
                        }
                    }
                }
                builtInInis.putAll(activeGameSpecificInis)
            }

            // Directorios internos donde Dolphin Libretro busca GameSettings y Triforce
            val targetGameSettingsDirs = buildList {
                add(File(dolphinSysDir, "GameSettings"))
                add(File(dolphinSysDir, "GameSettings/Triforce"))
                add(File(dolphinSysDir, "Triforce"))
                add(File(sysDirFile, "GameSettings"))
                add(File(sysDirFile, "Triforce"))
                for (uDir in candidateUserDirs) {
                    add(File(uDir, "GameSettings"))
                    add(File(uDir, "GameSettings/Triforce"))
                    add(File(uDir, "Triforce"))
                }
            }.distinctBy { it.absolutePath }

            for (dir in targetGameSettingsDirs) {
                dir.mkdirs()
                for ((iniFileName, iniContent) in builtInInis) {
                    try {
                        File(dir, iniFileName).writeText(iniContent)
                    } catch (_: Exception) {}
                }
            }

            // Directorio externo único bajo files/config/dolphin/GameSettings/ para edición cómoda del usuario
            val externalDolphinGameSettingsDir = context.getExternalFilesDir(null)?.let { ext ->
                File(ext, "config/dolphin/GameSettings")
            }
            if (externalDolphinGameSettingsDir != null) {
                externalDolphinGameSettingsDir.mkdirs()
                for ((iniFileName, iniContent) in builtInInis) {
                    try {
                        val dest = File(externalDolphinGameSettingsDir, iniFileName)
                        if (!dest.exists()) {
                            dest.writeText(iniContent)
                        }
                    } catch (_: Exception) {}
                }
            }

            // 2. Escanear y sincronizar cualquier archivo .ini personalizado que el usuario haya colocado en:
            //    - files/config/dolphin/GameSettings/ (y opcionalmente files/config/dolphin/Triforce/ si existe)
            //    - roms/triforce/, roms/triforce/GameSettings/, roms/triforce/Triforce/
            //    - <romFile.parentFile>/, <romFile.parentFile>/GameSettings/, <romFile.parentFile>/Triforce/
            val userSourceDirs = LinkedHashSet<File>()
            if (externalDolphinGameSettingsDir != null) {
                userSourceDirs.add(externalDolphinGameSettingsDir)
                val optionalTriforceCfg = File(externalDolphinGameSettingsDir.parentFile, "Triforce")
                if (optionalTriforceCfg.exists() && optionalTriforceCfg.isDirectory) {
                    userSourceDirs.add(optionalTriforceCfg)
                }
            }
            SystemPathResolver.getRomDirectory(context, "triforce", autoCreate = false)?.let { tfRomDir ->
                userSourceDirs.add(tfRomDir)
                userSourceDirs.add(File(tfRomDir, "GameSettings"))
                userSourceDirs.add(File(tfRomDir, "Triforce"))
                tfRomDir.listFiles()?.filter { it.isDirectory && (it.name.contains("Triforce", true) || it.name.contains("Dolphin", true) || it.name.contains("GameSettings", true)) }?.forEach { sub ->
                    userSourceDirs.add(sub)
                    userSourceDirs.add(File(sub, "GameSettings"))
                    userSourceDirs.add(File(sub, "Triforce"))
                }
            }
            romFile?.parentFile?.let { parent ->
                userSourceDirs.add(parent)
                userSourceDirs.add(File(parent, "GameSettings"))
                userSourceDirs.add(File(parent, "Triforce"))
            }

            var userInisCopied = 0
            for (srcDir in userSourceDirs) {
                if (!srcDir.exists() || !srcDir.isDirectory) continue
                val iniFiles = srcDir.listFiles()?.filter { it.isFile && it.extension.equals("ini", ignoreCase = true) && it.length() in 10L..512_000L } ?: continue
                for (iniFile in iniFiles) {
                    try {
                        val rawText = iniFile.readText()
                        val patchedText = ensureIniPatchesEnabled(rawText)
                        for (destDir in targetGameSettingsDirs) {
                            File(destDir, iniFile.name).writeText(patchedText)
                        }
                        userInisCopied++
                    } catch (_: Exception) {}
                }
            }

            // También soportar SAF mediante SafFastHelper si el usuario configuró la carpeta de Triforce mediante SAF
            if (triforceFolderUri != null) {
                try {
                    val rootChildren = SafFastHelper.listChildren(context, triforceFolderUri)
                    if (rootChildren.isNotEmpty()) {
                        val dirUrisToCheck = mutableListOf(triforceFolderUri)
                        for (child in rootChildren) {
                            if (child.isDirectory) {
                                val cName = child.name
                                if (cName.equals("GameSettings", true) || cName.equals("Triforce", true) || cName.contains("Dolphin", true) || cName.contains("Triforce", true)) {
                                    dirUrisToCheck.add(child.uri)
                                    SafFastHelper.findChildByName(context, child.uri, "GameSettings", ignoreCase = true)
                                        ?.takeIf { it.isDirectory }?.let { dirUrisToCheck.add(it.uri) }
                                    SafFastHelper.findChildByName(context, child.uri, "Triforce", ignoreCase = true)
                                        ?.takeIf { it.isDirectory }?.let { dirUrisToCheck.add(it.uri) }
                                }
                            }
                        }
                        for (docDirUri in dirUrisToCheck) {
                            for (docFile in SafFastHelper.listChildren(context, docDirUri)) {
                                val fName = docFile.name
                                if (!docFile.isDirectory && fName.endsWith(".ini", ignoreCase = true) && docFile.sizeBytes in 10L..512_000L) {
                                    context.contentResolver.openInputStream(docFile.uri)?.use { stream ->
                                        val rawText = stream.bufferedReader().readText()
                                        val patchedText = ensureIniPatchesEnabled(rawText)
                                        for (destDir in targetGameSettingsDirs) {
                                            File(destDir, fName).writeText(patchedText)
                                        }
                                        userInisCopied++
                                    }
                                }
                            }
                        }
                    }
                } catch (_: Exception) {}
            }

            // 3. Garantizar que el INI específico del juego que se está lanzando ahora mismo (ej. RELSAB.ini compartido entre GP1 y GP2)
            // tenga siempre los códigos activos exactos del juego en ejecución (incluyendo $Disable CAM en GP1).
            if (activeGameSpecificInis.isNotEmpty()) {
                for (dir in targetGameSettingsDirs) {
                    for ((iniFileName, iniContent) in activeGameSpecificInis) {
                        try {
                            File(dir, iniFileName).writeText(iniContent)
                        } catch (_: Exception) {}
                    }
                }
            }

            if (isTriforce || isMk2 || isMk1 || isFzeroAx) {
                TelemetryLogger.log(
                    "TRIFORCE_INI",
                    "✅ GameSettings de Sega Triforce activados para '$cleanName' (ID: ${discId6 ?: rawHeaderId6 ?: "AUTO"}, MK1=$isMk1, MK2=$isMk2, INIs usuario: $userInisCopied)"
                )
            }
        } catch (e: Exception) {
            TelemetryLogger.logError("TRIFORCE_INI", "Error instalando GameSettings de Triforce: ${e.message}", e)
        }
    }
}

