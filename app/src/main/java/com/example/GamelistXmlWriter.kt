package com.example

import android.content.Context
import android.net.Uri
import android.util.Log
import android.util.Xml
import androidx.documentfile.provider.DocumentFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.xmlpull.v1.XmlSerializer
import java.io.File
import java.io.OutputStream

/**
 * Android XmlSerializer based writer for EmulationStation gamelist.xml.
 * Formats XML cleanly with proper indentation on Dispatchers.IO.
 */
object GamelistXmlWriter {

    const val APP_SIGNATURE = GamelistRepository.GAMELIST_APP_SIGNATURE
    const val APP_VERSION = "1.0"
    private const val GAMELIST_FILENAME = GamelistRepository.GAMELIST_FILENAME

    suspend fun writeWithUri(
        context: Context,
        systemId: String,
        systemUri: Uri? = null,
        systemDir: File? = null,
        games: List<GameEntry>
    ): Boolean = withContext(Dispatchers.IO) {
        if (games.isEmpty()) return@withContext false
        var written = false

        val effectiveUri = systemUri ?: SystemPathResolver.getRomDirectoryUri(context, systemId)
        val directPhysicalDir = systemDir
            ?: (if (effectiveUri?.scheme == "file") effectiveUri.path?.let { File(it) } else null)
            ?: effectiveUri?.let { try { BoxartManager.resolveDirectoryFromUri(it) } catch (_: Exception) { null } }

        // 1. Escribir a File estándar si directPhysicalDir existe y es directorio físico accesible y escribible
        if (directPhysicalDir != null && directPhysicalDir.exists() && directPhysicalDir.isDirectory && directPhysicalDir.canWrite()) {
            try {
                directPhysicalDir.listFiles()?.forEach { f ->
                    if (f.isFile && f.name.contains("gamelist", ignoreCase = true) && f.name.lowercase().endsWith(".xml")) {
                        if (!f.name.equals(GAMELIST_FILENAME, ignoreCase = false)) {
                            try { f.delete() } catch (_: Exception) {}
                        }
                    }
                }
                val gamelistFile = File(directPhysicalDir, GAMELIST_FILENAME)
                gamelistFile.outputStream().use { outputStream ->
                    write(outputStream, games)
                }
                Log.d("RetroEMU", "gamelist.xml guardado exitosamente via File directo en: ${gamelistFile.absolutePath}")
                written = true
            } catch (e: Exception) {
                Log.w("RetroEMU", "Error escribiendo gamelist en directPhysicalDir para $systemId: ${e.message}")
            }
        }

        // 2. Escribir mediante SAF effectiveUri si está disponible y es content URI
        if (!written && effectiveUri != null && effectiveUri.scheme == "content") {
            try {
                val gamelistUri = getOrCreateGamelistUri(context, effectiveUri)
                if (gamelistUri != null) {
                    val os = try {
                        context.contentResolver.openOutputStream(gamelistUri, "wt")
                            ?: context.contentResolver.openOutputStream(gamelistUri, "w")
                    } catch (_: Exception) {
                        try { context.contentResolver.openOutputStream(gamelistUri) } catch (_: Exception) { null }
                    }
                    if (os != null) {
                        os.use { outputStream -> write(outputStream, games) }
                        Log.d("RetroEMU", "gamelist.xml guardado exitosamente via SAF effectiveUri: $gamelistUri")
                        written = true
                    }
                }
            } catch (e: Exception) {
                Log.w("RetroEMU", "Fallo al escribir gamelist via effectiveUri SAF para $systemId: ${e.message}")
            }
        }

        // 3. Comprobar subcarpeta bajo SAF romsRootPath usando el resolver de rutas existente
        val resolvedUri = SystemPathResolver.getRomDirectoryUri(context, systemId)
        if (!written && resolvedUri != null && resolvedUri.scheme == "content" && resolvedUri != effectiveUri) {
            try {
                val gamelistUri = getOrCreateGamelistUri(context, resolvedUri)
                if (gamelistUri != null) {
                    val os = try {
                        context.contentResolver.openOutputStream(gamelistUri, "wt")
                            ?: context.contentResolver.openOutputStream(gamelistUri, "w")
                    } catch (_: Exception) {
                        try { context.contentResolver.openOutputStream(gamelistUri) } catch (_: Exception) { null }
                    }
                    if (os != null) {
                        os.use { outputStream -> write(outputStream, games) }
                        Log.d("RetroEMU", "gamelist.xml guardado exitosamente via SAF resolvedUri: $gamelistUri")
                        written = true
                    }
                }
            } catch (e: Exception) {
                Log.w("RetroEMU", "Fallo al escribir via SAF resolvedUri para $systemId: ${e.message}")
            }
        }

        // 4. Si aún no se escribió físicamente, intentar resolver o auto-crear la carpeta física del sistema
        if (!written) {
            val fallbackDir = directPhysicalDir
                ?: SystemPathResolver.getRomDirectory(context, systemId, autoCreate = true)
                ?: BoxartManager.getSystemRomDirectory(context, systemId)

            if (fallbackDir != null) {
                if (!fallbackDir.exists()) {
                    try { fallbackDir.mkdirs() } catch (_: Exception) {}
                }
                if (fallbackDir.exists() && fallbackDir.isDirectory && fallbackDir.canWrite()) {
                    try {
                        fallbackDir.listFiles()?.forEach { f ->
                            if (f.isFile && f.name.contains("gamelist", ignoreCase = true) && f.name.lowercase().endsWith(".xml")) {
                                if (!f.name.equals(GAMELIST_FILENAME, ignoreCase = false)) {
                                    try { f.delete() } catch (_: Exception) {}
                                }
                            }
                        }
                        val gamelistFile = File(fallbackDir, GAMELIST_FILENAME)
                        gamelistFile.outputStream().use { outputStream ->
                            write(outputStream, games)
                        }
                        Log.d("RetroEMU", "gamelist.xml guardado exitosamente via fallback File en: ${gamelistFile.absolutePath}")
                        written = true
                    } catch (e: Exception) {
                        Log.w("RetroEMU", "Error al escribir gamelist.xml via fallback File: ${e.message}")
                    }
                }
            }
        }

        written
    }

    private fun getOrCreateGamelistUri(context: Context, dirUri: Uri): Uri? {
        val children = try { SafFastHelper.listChildren(context, dirUri) } catch (_: Exception) { emptyList() }
        var targetUri: Uri? = null

        for (child in children) {
            if (child.isDirectory) continue
            val name = child.name
            if (name.equals(GAMELIST_FILENAME, ignoreCase = true)) {
                if (targetUri == null) {
                    targetUri = child.uri
                } else {
                    try { DocumentFile.fromSingleUri(context, child.uri)?.delete() } catch (_: Exception) {}
                }
            } else if (name.contains("gamelist", ignoreCase = true) && name.lowercase().endsWith(".xml")) {
                try {
                    DocumentFile.fromSingleUri(context, child.uri)?.delete()
                    Log.d("RetroEMU", "Eliminado archivo gamelist duplicado SAF: $name")
                } catch (e: Exception) {
                    Log.w("RetroEMU", "No se pudo eliminar duplicado $name: ${e.message}")
                }
            }
        }

        if (targetUri != null) {
            return targetUri
        }

        val dirDoc = try { DocumentFile.fromTreeUri(context, dirUri) } catch (_: Exception) { null } ?: return null
        if (!dirDoc.isDirectory) return null

        return try {
            (dirDoc.createFile("application/xml", GAMELIST_FILENAME)
                ?: dirDoc.createFile("text/xml", GAMELIST_FILENAME)
                ?: dirDoc.createFile("*/*", GAMELIST_FILENAME))?.uri
        } catch (_: Exception) {
            null
        }
    }

    suspend fun write(context: Context, systemId: String, systemDir: File?, games: List<GameEntry>): Boolean =
        writeWithUri(context, systemId, null, systemDir, games)

    suspend fun write(file: File, games: List<GameEntry>): Boolean = withContext(Dispatchers.IO) {
        try {
            val parentDir = file.parentFile
            if (parentDir != null && !parentDir.exists()) {
                parentDir.mkdirs()
            }
            file.outputStream().use { outputStream ->
                write(outputStream, games)
            }
            true
        } catch (e: Exception) {
            Log.e("GamelistXmlWriter", "Error writing gamelist.xml: ${file.absolutePath}", e)
            false
        }
    }

    suspend fun write(outputStream: OutputStream, games: List<GameEntry>) = withContext(Dispatchers.IO) {
        val sortedGames = games.sortedWith(
            compareBy(String.CASE_INSENSITIVE_ORDER) { game ->
                if (game.name.isNotBlank()) game.name else game.path.substringAfterLast('/').substringAfterLast('\\')
            }
        )
        val serializer = Xml.newSerializer()
        serializer.setOutput(outputStream, "UTF-8")
        serializer.startDocument("UTF-8", true)
        try {
            serializer.setFeature("http://xmlpull.org/v1/doc/features.html#indent-output", true)
        } catch (e: Exception) {
            // Feature might not be supported on older implementations; falling back cleanly
        }

        serializer.text("\n")
        serializer.startTag("", "gameList")
        serializer.attribute("", "app", APP_SIGNATURE)
        serializer.attribute("", "version", APP_VERSION)
        serializer.text("\n")

        for (game in sortedGames) {
            serializer.text("  ")
            serializer.startTag("", "game")
            if (game.id.isNotBlank()) {
                serializer.attribute("", "id", game.id)
            }
            serializer.text("\n")

            writeTag(serializer, "path", formatRelativePath(game.path))
            writeTag(serializer, "name", game.name)
            writeTag(serializer, "desc", game.desc)
            writeTag(serializer, "image", formatRelativePath(game.image))
            writeTag(serializer, "video", formatRelativePath(game.video))
            writeTag(serializer, "marquee", formatRelativePath(game.marquee))
            writeTag(serializer, "thumbnail", formatRelativePath(game.thumbnail))
            writeTag(serializer, "fanart", formatRelativePath(game.fanart))
            writeTag(serializer, "manual", formatRelativePath(game.manual))
            writeTag(serializer, "bezel", formatRelativePath(game.bezel))
            writeTag(serializer, "rating", game.rating)
            writeTag(serializer, "releasedate", game.releaseDate)
            writeTag(serializer, "developer", game.developer)
            writeTag(serializer, "publisher", game.publisher)
            writeTag(serializer, "genre", game.genre)
            writeTag(serializer, "players", game.players)
            writeTag(serializer, "playcount", game.playCount)
            writeTag(serializer, "lastplayed", game.lastPlayed)
            writeTag(serializer, "favorite", game.favorite)
            writeTag(serializer, "crc32", game.crc32)
            writeTag(serializer, "md5", game.md5)
            writeTag(serializer, "lang", game.lang)
            writeTag(serializer, "region", game.region)

            serializer.text("  ")
            serializer.endTag("", "game")
            serializer.text("\n")
        }

        serializer.endTag("", "gameList")
        serializer.text("\n")
        serializer.endDocument()
        serializer.flush()
    }

    private fun formatRelativePath(path: String): String {
        val trimmed = path.trim()
        if (trimmed.isBlank()) return ""
        val normalized = trimmed.replace('\\', '/')
        return if (normalized.startsWith("./") || normalized.startsWith("/")) {
            normalized
        } else {
            "./$normalized"
        }
    }

    private fun writeTag(serializer: XmlSerializer, tagName: String, value: String) {
        if (value.isNotBlank()) {
            serializer.text("    ")
            serializer.startTag("", tagName)
            serializer.text(value)
            serializer.endTag("", tagName)
            serializer.text("\n")
        }
    }
}
