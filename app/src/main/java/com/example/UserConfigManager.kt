package com.example

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Environment
import androidx.core.content.FileProvider
import androidx.documentfile.provider.DocumentFile
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Gestiona el almacenamiento permanente de configuraciones de usuario en una carpeta
 * externa (por defecto /storage/emulated/0/RetroEMU) para que los datos NO se borren al
 * desinstalar la aplicación y puedan compartirse entre dispositivos o con el desarrollador.
 *
 * Almacena archivos independientes:
 * - favorites.json: Lista de juegos favoritos.
 * - key_mappings.json: Configuración de botones físicos/Bluetooth de los mandos.
 * - controls_layout.json: Posición y ajustes de los controles táctiles (overlays) por sistema.
 */
object UserConfigManager {

    const val DEFAULT_DIR_NAME = "RetroEMU"
    const val FILE_FAVORITES = "favorites.json"
    const val FILE_KEY_MAPPINGS = "key_mappings.json"
    const val FILE_CONTROLS_LAYOUT = "controls_layout.json"
    const val FILE_RETROACHIEVEMENTS = "retroachievements.json"
    const val FILE_RA_HISTORY = "ra_unlocked_history.json"
    const val FILE_APP_SETTINGS = "app_settings.json"
    const val FILE_PATHS_CONFIG = "paths_config.json"
    const val FILE_RECENTS = "recents.json"
    const val FILE_RA_TRANSLATIONS = "ra_es_translations.json"
    const val FILE_RA_BADGE_CACHE = "ra_rom_badge_cache.json"
    const val DIR_BIOS = "bios"

    @Volatile
    var activeUserConfigFolderUri: String? = null

    data class SavedRaSession(
        val enabled: Boolean = true,
        val hardcoreMode: Boolean = false,
        val username: String = "",
        val password: String = "",
        val token: String = "",
        val userScore: Int = 0,
        val softcoreScore: Int = 0
    )

    data class ConfigFileInfo(
        val fileName: String = "",
        val displayName: String = "",
        val exists: Boolean = false,
        val sizeBytes: Long = 0L,
        val lastModifiedFormatted: String = "",
        val detailSummary: String = ""
    )

    data class UserConfigFolderStatus(
        val folderDisplayPath: String = "",
        val isCustomSaf: Boolean = false,
        val favorites: ConfigFileInfo = ConfigFileInfo(),
        val keyMappings: ConfigFileInfo = ConfigFileInfo(),
        val controlsLayout: ConfigFileInfo = ConfigFileInfo(),
        val retroAchievements: ConfigFileInfo = ConfigFileInfo(),
        val appSettings: ConfigFileInfo = ConfigFileInfo(),
        val pathsConfig: ConfigFileInfo = ConfigFileInfo(),
        val recents: ConfigFileInfo = ConfigFileInfo(),
        val raCaches: ConfigFileInfo = ConfigFileInfo(),
        val biosFolder: ConfigFileInfo = ConfigFileInfo()
    )

    fun getDefaultConfigDir(): File {
        val root = Environment.getExternalStorageDirectory()
        return File(root, DEFAULT_DIR_NAME)
    }

    fun getResolvedFolderDisplay(customUriOrPath: String?): String {
        if (customUriOrPath.isNullOrBlank()) {
            return getDefaultConfigDir().absolutePath
        }
        if (customUriOrPath.startsWith("content://")) {
            val uri = Uri.parse(customUriOrPath)
            val docId = uri.lastPathSegment ?: ""
            val cleanDoc = docId.substringAfterLast(':').ifBlank { docId }
            return "SAF: $cleanDoc"
        }
        return customUriOrPath
    }

    internal fun getTargetFileOrDoc(
        context: Context,
        folderUriOrPath: String?,
        fileName: String,
        createIfMissing: Boolean = false
    ): Pair<File?, DocumentFile?> {
        val pathOrUri = folderUriOrPath?.trim()?.ifBlank { null }
        if (pathOrUri == null || !pathOrUri.startsWith("content://")) {
            val targetDir = if (pathOrUri != null) File(pathOrUri) else getDefaultConfigDir()
            if (!targetDir.exists()) {
                targetDir.mkdirs()
            }
            val file = File(targetDir, fileName)
            return file to null
        }

        // SAF URI
        val treeUri = Uri.parse(pathOrUri)
        val dirDoc = DocumentFile.fromTreeUri(context, treeUri) ?: return null to null
        val existingDoc = dirDoc.findFile(fileName)
        if (existingDoc != null) {
            return null to existingDoc
        }
        if (createIfMissing) {
            val newDoc = dirDoc.createFile("application/json", fileName)
            return null to newDoc
        }
        return null to null
    }

    internal fun writeTextToConfig(
        context: Context,
        folderUriOrPath: String?,
        fileName: String,
        content: String
    ): Boolean {
        return try {
            val (file, doc) = getTargetFileOrDoc(context, folderUriOrPath, fileName, createIfMissing = true)
            if (file != null) {
                val parent = file.parentFile
                if (parent != null && !parent.exists()) parent.mkdirs()
                file.writeText(content, Charsets.UTF_8)
                true
            } else if (doc != null) {
                context.contentResolver.openOutputStream(doc.uri, "wt")?.use { out ->
                    out.write(content.toByteArray(Charsets.UTF_8))
                    out.flush()
                }
                true
            } else {
                false
            }
        } catch (e: Exception) {
            TelemetryLogger.logError("USER_CONFIG", "Error escribiendo $fileName: ${e.message}", e)
            false
        }
    }

    internal fun readTextFromConfig(
        context: Context,
        folderUriOrPath: String?,
        fileName: String
    ): String? {
        return try {
            val (file, doc) = getTargetFileOrDoc(context, folderUriOrPath, fileName, createIfMissing = false)
            if (file != null && file.exists() && file.isFile) {
                file.readText(Charsets.UTF_8)
            } else if (doc != null && doc.exists()) {
                context.contentResolver.openInputStream(doc.uri)?.use { stream ->
                    stream.bufferedReader(Charsets.UTF_8).readText()
                }
            } else {
                null
            }
        } catch (e: Exception) {
            TelemetryLogger.logError("USER_CONFIG", "Error leyendo $fileName: ${e.message}", e)
            null
        }
    }

    // =========================================================================
    // 1. FAVORITOS (favorites.json)
    // =========================================================================

    fun exportFavorites(
        context: Context,
        folderUriOrPath: String?,
        favorites: Set<String>
    ): Pair<Boolean, String> {
        return try {
            val root = JSONObject().apply {
                put("app", "RetroEMU")
                put("type", "favorites")
                put("version", 1)
                put("timestamp", System.currentTimeMillis())
                put("lastModified", SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date()))
                put("count", favorites.size)
                val arr = JSONArray()
                favorites.sorted().forEach { arr.put(it) }
                put("favorites", arr)
            }
            val formattedJson = root.toString(2)
            val ok = writeTextToConfig(context, folderUriOrPath, FILE_FAVORITES, formattedJson)
            if (ok) {
                TelemetryLogger.log("USER_CONFIG", "✓ Guardados ${favorites.size} favoritos en $FILE_FAVORITES")
                true to "✓ Guardados ${favorites.size} juegos favoritos en $FILE_FAVORITES"
            } else {
                false to "❌ No se pudo escribir $FILE_FAVORITES en la carpeta de usuario"
            }
        } catch (e: Exception) {
            false to "❌ Error exportando favoritos: ${e.message}"
        }
    }

    fun importFavorites(context: Context, folderUriOrPath: String?): Set<String>? {
        val raw = readTextFromConfig(context, folderUriOrPath, FILE_FAVORITES) ?: return null
        return try {
            val trimmed = raw.trim()
            val result = mutableSetOf<String>()
            if (trimmed.startsWith("[")) {
                val arr = JSONArray(trimmed)
                for (i in 0 until arr.length()) {
                    val s = arr.optString(i)
                    if (s.isNotBlank()) result.add(s)
                }
            } else {
                val obj = JSONObject(trimmed)
                val arr = obj.optJSONArray("favorites")
                if (arr != null) {
                    for (i in 0 until arr.length()) {
                        val s = arr.optString(i)
                        if (s.isNotBlank()) result.add(s)
                    }
                }
            }
            TelemetryLogger.log("USER_CONFIG", "✓ Cargados ${result.size} favoritos desde $FILE_FAVORITES")
            result
        } catch (e: Exception) {
            TelemetryLogger.logError("USER_CONFIG", "Error parseando $FILE_FAVORITES", e)
            null
        }
    }

    // =========================================================================
    // 2. CONFIGURACIÓN DE MANDOS (key_mappings.json)
    // =========================================================================

    fun exportKeyMappings(
        context: Context,
        folderUriOrPath: String?
    ): Pair<Boolean, String> {
        return try {
            val root = JSONObject().apply {
                put("app", "RetroEMU")
                put("type", "key_mappings")
                put("version", 1)
                put("timestamp", System.currentTimeMillis())
                put("lastModified", SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date()))
                put("menuButtonKeyCode", KeyMappingManager.getMenuButtonKeyCode())
                put("hotkeyButtonKeyCode", KeyMappingManager.getHotkeyButtonKeyCode())
                put("hotkey_mappings", JSONObject(KeyMappingManager.hotkeyMappingsToJson()))

                // Global mappings
                val globalObj = JSONObject(KeyMappingManager.toJson("GLOBAL"))
                put("global_mappings", globalObj)

                // Per-system mappings
                val perSysObj = JSONObject(KeyMappingManager.perSystemToJson())
                put("per_system_mappings", perSysObj)
            }
            val formatted = root.toString(2)
            val ok = writeTextToConfig(context, folderUriOrPath, FILE_KEY_MAPPINGS, formatted)
            if (ok) {
                TelemetryLogger.log("USER_CONFIG", "✓ Guardados mapeos de mandos en $FILE_KEY_MAPPINGS")
                true to "✓ Configuración de mandos guardada en $FILE_KEY_MAPPINGS"
            } else {
                false to "❌ No se pudo escribir $FILE_KEY_MAPPINGS en la carpeta de usuario"
            }
        } catch (e: Exception) {
            false to "❌ Error exportando mandos: ${e.message}"
        }
    }

    fun importKeyMappings(context: Context, folderUriOrPath: String?): Boolean {
        val raw = readTextFromConfig(context, folderUriOrPath, FILE_KEY_MAPPINGS) ?: return false
        return try {
            val obj = JSONObject(raw)
            if (obj.has("menuButtonKeyCode")) {
                val menuCode = obj.optInt("menuButtonKeyCode", 0)
                if (menuCode > 0) KeyMappingManager.setMenuButtonKeyCode(menuCode)
            }
            if (obj.has("hotkeyButtonKeyCode")) {
                KeyMappingManager.setHotkeyButtonKeyCode(obj.optInt("hotkeyButtonKeyCode", android.view.KeyEvent.KEYCODE_BUTTON_SELECT))
            }
            if (obj.has("hotkey_mappings")) {
                KeyMappingManager.loadHotkeyMappingsFromJson(obj.getJSONObject("hotkey_mappings").toString())
            }
            if (obj.has("global_mappings")) {
                KeyMappingManager.loadFromJson(obj.getJSONObject("global_mappings").toString())
            }
            if (obj.has("per_system_mappings")) {
                KeyMappingManager.loadPerSystemFromJson(obj.getJSONObject("per_system_mappings").toString())
            }
            TelemetryLogger.log("USER_CONFIG", "✓ Configuración de mandos cargada desde $FILE_KEY_MAPPINGS")
            true
        } catch (e: Exception) {
            TelemetryLogger.logError("USER_CONFIG", "Error parseando $FILE_KEY_MAPPINGS", e)
            false
        }
    }

    // =========================================================================
    // 3. POSICIÓN DE OVERLAYS / CONTROLES TÁCTILES (controls_layout.json)
    // =========================================================================

    fun exportControlsLayout(
        context: Context,
        folderUriOrPath: String?,
        layoutJson: String?
    ): Pair<Boolean, String> {
        return try {
            val contentObj = if (!layoutJson.isNullOrBlank()) {
                try { JSONObject(layoutJson) } catch (_: Exception) { JSONObject() }
            } else {
                JSONObject()
            }
            val root = JSONObject().apply {
                put("app", "RetroEMU")
                put("type", "controls_layout")
                put("version", 1)
                put("timestamp", System.currentTimeMillis())
                put("lastModified", SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date()))
                put("layouts_count", contentObj.length())
                put("layouts", contentObj)
            }
            val formatted = root.toString(2)
            val ok = writeTextToConfig(context, folderUriOrPath, FILE_CONTROLS_LAYOUT, formatted)
            if (ok) {
                TelemetryLogger.log("USER_CONFIG", "✓ Guardadas posiciones de overlays en $FILE_CONTROLS_LAYOUT")
                true to "✓ Posición de controles y overlays guardada en $FILE_CONTROLS_LAYOUT"
            } else {
                false to "❌ No se pudo escribir $FILE_CONTROLS_LAYOUT en la carpeta de usuario"
            }
        } catch (e: Exception) {
            false to "❌ Error exportando controles táctiles: ${e.message}"
        }
    }

    fun importControlsLayout(context: Context, folderUriOrPath: String?): String? {
        val raw = readTextFromConfig(context, folderUriOrPath, FILE_CONTROLS_LAYOUT) ?: return null
        return try {
            val trimmed = raw.trim()
            val obj = JSONObject(trimmed)
            if (obj.has("layouts")) {
                obj.getJSONObject("layouts").toString()
            } else {
                trimmed
            }
        } catch (e: Exception) {
            TelemetryLogger.logError("USER_CONFIG", "Error parseando $FILE_CONTROLS_LAYOUT", e)
            null
        }
    }

    // =========================================================================
    // 4. RETROACHIEVEMENTS (retroachievements.json)
    // =========================================================================

    fun exportRetroAchievements(
        context: Context,
        folderUriOrPath: String?,
        session: SavedRaSession
    ): Pair<Boolean, String> {
        if (session.username.isBlank() || (session.token.isBlank() && session.password.isBlank())) {
            return false to "❌ No hay sesión activa de RetroAchievements para guardar"
        }
        return try {
            val root = JSONObject().apply {
                put("app", "RetroEMU")
                put("type", "retroachievements")
                put("version", 1)
                put("timestamp", System.currentTimeMillis())
                put("lastModified", SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date()))
                put("enabled", session.enabled)
                put("hardcoreMode", session.hardcoreMode)
                put("username", session.username.trim())
                put("password", session.password)
                put("token", session.token)
                put("userScore", session.userScore)
                put("softcoreScore", session.softcoreScore)
            }
            val ok = writeTextToConfig(context, folderUriOrPath, FILE_RETROACHIEVEMENTS, root.toString(2))
            if (ok) {
                TelemetryLogger.log("USER_CONFIG", "✓ Sesión RetroAchievements guardada en $FILE_RETROACHIEVEMENTS (${session.username})")
                true to "✓ Sesión de RetroAchievements (${session.username}) guardada en $FILE_RETROACHIEVEMENTS"
            } else {
                false to "❌ No se pudo escribir $FILE_RETROACHIEVEMENTS en la carpeta de usuario"
            }
        } catch (e: Exception) {
            false to "❌ Error exportando RetroAchievements: ${e.message}"
        }
    }

    fun importRetroAchievements(context: Context, folderUriOrPath: String?): SavedRaSession? {
        val raw = readTextFromConfig(context, folderUriOrPath, FILE_RETROACHIEVEMENTS) ?: return null
        return try {
            val obj = JSONObject(raw.trim())
            val username = obj.optString("username", "").trim()
            val password = obj.optString("password", "")
            val token = obj.optString("token", "")
            if (username.isBlank() || (token.isBlank() && password.isBlank())) {
                return null
            }
            val session = SavedRaSession(
                enabled = obj.optBoolean("enabled", true),
                hardcoreMode = obj.optBoolean("hardcoreMode", false),
                username = username,
                password = password,
                token = token,
                userScore = obj.optInt("userScore", 0),
                softcoreScore = obj.optInt("softcoreScore", 0)
            )
            TelemetryLogger.log("USER_CONFIG", "✓ Sesión RetroAchievements leída desde $FILE_RETROACHIEVEMENTS ($username)")
            session
        } catch (e: Exception) {
            TelemetryLogger.logError("USER_CONFIG", "Error parseando $FILE_RETROACHIEVEMENTS", e)
            null
        }
    }

    fun clearRetroAchievements(context: Context, folderUriOrPath: String?): Boolean {
        return try {
            val (file, doc) = getTargetFileOrDoc(context, folderUriOrPath, FILE_RETROACHIEVEMENTS, createIfMissing = false)
            when {
                file != null && file.exists() -> file.delete()
                doc != null && doc.exists() -> {
                    if (!doc.delete()) {
                        writeTextToConfig(context, folderUriOrPath, FILE_RETROACHIEVEMENTS, "{}")
                    } else true
                }
                else -> true
            }
        } catch (e: Exception) {
            TelemetryLogger.logError("USER_CONFIG", "Error limpiando $FILE_RETROACHIEVEMENTS: ${e.message}", e)
            false
        }
    }

    // =========================================================================
    // 4B. HISTORIAL DE LOGROS GANADOS (ra_unlocked_history.json)
    // =========================================================================

    fun exportRaUnlockedHistory(
        context: Context,
        folderUriOrPath: String?,
        entries: List<RaUnlockedLogEntry>
    ): Boolean {
        return try {
            val trimmed = entries.take(1000)
            val arr = JSONArray()
            for (e in trimmed) {
                arr.put(
                    JSONObject().apply {
                        put("timestampMs", e.timestampMs)
                        put("formattedDateTime", e.formattedDateTime)
                        put("gameTitle", e.gameTitle)
                        put("gameId", e.gameId)
                        put("achievementTitle", e.achievementTitle)
                        put("achievementDescription", e.achievementDescription)
                        if (e.achievementTitleEs.isNotBlank()) {
                            put("achievementTitleEs", e.achievementTitleEs)
                        }
                        if (e.achievementDescriptionEs.isNotBlank()) {
                            put("achievementDescriptionEs", e.achievementDescriptionEs)
                        }
                        put("points", e.points)
                        put("isHardcore", e.isHardcore)
                        put("systemTag", e.systemTag)
                    }
                )
            }
            val root = JSONObject().apply {
                put("app", "RetroEMU")
                put("type", "ra_unlocked_history")
                put("version", 1)
                put("count", trimmed.size)
                put("entries", arr)
            }
            val jsonText = root.toString(2)
            // Always keep a fast internal copy too
            runCatching {
                File(context.filesDir, FILE_RA_HISTORY).writeText(jsonText)
            }
            writeTextToConfig(context, folderUriOrPath, FILE_RA_HISTORY, jsonText)
        } catch (e: Exception) {
            TelemetryLogger.logError("USER_CONFIG", "Error guardando $FILE_RA_HISTORY: ${e.message}", e)
            false
        }
    }

    fun importRaUnlockedHistory(context: Context, folderUriOrPath: String?): List<RaUnlockedLogEntry> {
        val rawFromConfig = readTextFromConfig(context, folderUriOrPath, FILE_RA_HISTORY)
        val raw = rawFromConfig ?: runCatching {
            val f = File(context.filesDir, FILE_RA_HISTORY)
            if (f.exists() && f.isFile) f.readText() else null
        }.getOrNull() ?: return emptyList()

        return try {
            val root = JSONObject(raw.trim())
            val arr = root.optJSONArray("entries") ?: return emptyList()
            val list = ArrayList<RaUnlockedLogEntry>(arr.length())
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val achTitle = o.optString("achievementTitle", "").trim()
                if (achTitle.isEmpty() ||
                    achTitle.startsWith("Warning:", ignoreCase = true) ||
                    achTitle.contains("Unknown Emulator", ignoreCase = true)
                ) continue
                list.add(
                    RaUnlockedLogEntry(
                        timestampMs = o.optLong("timestampMs", 0L),
                        formattedDateTime = o.optString("formattedDateTime", ""),
                        gameTitle = o.optString("gameTitle", "Juego"),
                        gameId = o.optInt("gameId", 0),
                        achievementTitle = achTitle,
                        achievementDescription = o.optString("achievementDescription", ""),
                        achievementTitleEs = o.optString("achievementTitleEs", ""),
                        achievementDescriptionEs = o.optString("achievementDescriptionEs", ""),
                        points = o.optInt("points", 0),
                        isHardcore = o.optBoolean("isHardcore", false),
                        systemTag = o.optString("systemTag", "")
                    )
                )
            }
            list.sortedByDescending { it.timestampMs }
        } catch (e: Exception) {
            TelemetryLogger.logError("USER_CONFIG", "Error parseando $FILE_RA_HISTORY", e)
            emptyList()
        }
    }

    fun clearRaUnlockedHistory(context: Context, folderUriOrPath: String?): Boolean {
        return try {
            runCatching { File(context.filesDir, FILE_RA_HISTORY).delete() }
            val (file, doc) = getTargetFileOrDoc(context, folderUriOrPath, FILE_RA_HISTORY, createIfMissing = false)
            when {
                file != null && file.exists() -> file.delete()
                doc != null && doc.exists() -> {
                    if (!doc.delete()) {
                        writeTextToConfig(context, folderUriOrPath, FILE_RA_HISTORY, "{\"entries\":[]}")
                    } else true
                }
                else -> true
            }
        } catch (e: Exception) {
            TelemetryLogger.logError("USER_CONFIG", "Error limpiando $FILE_RA_HISTORY: ${e.message}", e)
            false
        }
    }

    // =========================================================================
    // 5. ACCIONES GLOBALES: EXPORTAR / IMPORTAR TODO
    // =========================================================================

    fun exportAll(
        context: Context,
        folderUriOrPath: String?,
        favorites: Set<String>,
        layoutJson: String?,
        raSession: SavedRaSession? = null
    ): Pair<Boolean, String> {
        val (favOk, favMsg) = exportFavorites(context, folderUriOrPath, favorites)
        val (keyOk, keyMsg) = exportKeyMappings(context, folderUriOrPath)
        val (layOk, layMsg) = exportControlsLayout(context, folderUriOrPath, layoutJson)
        val hasRaSession = raSession != null && raSession.username.isNotBlank() && (raSession.token.isNotBlank() || raSession.password.isNotBlank())
        val (raOk, raMsg) = if (hasRaSession) {
            exportRetroAchievements(context, folderUriOrPath, raSession!!)
        } else {
            true to ""
        }

        val success = favOk && keyOk && layOk && raOk
        val folderDisp = getResolvedFolderDisplay(folderUriOrPath)
        val raLine = if (hasRaSession) "\n• $FILE_RETROACHIEVEMENTS (${raSession!!.username})" else ""
        val summary = if (success) {
            "✓ Los archivos se han guardado con éxito en:\n$folderDisp\n• $FILE_FAVORITES (${favorites.size} favoritos)\n• $FILE_KEY_MAPPINGS (botones mandos)\n• $FILE_CONTROLS_LAYOUT (posiciones overlays)$raLine"
        } else {
            "⚠️ Exportación parcial en $folderDisp:\n$favMsg\n$keyMsg\n$layMsg" + (if (hasRaSession) "\n$raMsg" else "")
        }
        return success to summary
    }

    fun importAll(
        context: Context,
        folderUriOrPath: String?
    ): Triple<Set<String>?, Boolean, String?> {
        val favs = importFavorites(context, folderUriOrPath)
        val keyOk = importKeyMappings(context, folderUriOrPath)
        val layout = importControlsLayout(context, folderUriOrPath)
        return Triple(favs, keyOk, layout)
    }

    // =========================================================================
    // 5. ESTADO E INFORMACIÓN DE ARCHIVOS
    // =========================================================================

    fun getStatus(context: Context, folderUriOrPath: String?): UserConfigFolderStatus {
        val displayPath = getResolvedFolderDisplay(folderUriOrPath)
        val isSaf = folderUriOrPath?.startsWith("content://") == true
        val dateFormat = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())

        fun inspect(fileName: String, displayName: String, countExtractor: (String) -> Int): ConfigFileInfo {
            val (file, doc) = getTargetFileOrDoc(context, folderUriOrPath, fileName, createIfMissing = false)
            val exists = (file != null && file.exists() && file.isFile) || (doc != null && doc.exists())
            val size = if (file != null && exists) file.length() else if (doc != null && exists) doc.length() else 0L
            val lastMod = if (file != null && exists) file.lastModified() else if (doc != null && exists) doc.lastModified() else 0L
            val modFormatted = if (lastMod > 0) dateFormat.format(Date(lastMod)) else "No existe"

            val count = if (exists) {
                val txt = readTextFromConfig(context, folderUriOrPath, fileName) ?: ""
                countExtractor(txt)
            } else 0

            val summary = when {
                !exists -> "No creado aún"
                fileName == FILE_FAVORITES -> "$count juegos guardados (${formatFileSize(size)})"
                fileName == FILE_KEY_MAPPINGS -> "Configuración de mandos (${formatFileSize(size)})"
                fileName == FILE_RETROACHIEVEMENTS -> {
                    val user = runCatching {
                        JSONObject(readTextFromConfig(context, folderUriOrPath, fileName) ?: "").optString("username", "")
                    }.getOrDefault("")
                    if (user.isNotBlank()) "Usuario: $user (${formatFileSize(size)})" else "Sin sesión activa (${formatFileSize(size)})"
                }
                else -> "$count esquemas de controles (${formatFileSize(size)})"
            }

            return ConfigFileInfo(
                fileName = fileName,
                displayName = displayName,
                exists = exists,
                sizeBytes = size,
                lastModifiedFormatted = modFormatted,
                detailSummary = summary
            )
        }

        val favInfo = inspect(FILE_FAVORITES, "⭐ Juegos Favoritos") { txt ->
            try {
                if (txt.trim().startsWith("[")) JSONArray(txt).length()
                else JSONObject(txt).optJSONArray("favorites")?.length() ?: 0
            } catch (_: Exception) { 0 }
        }

        val keyInfo = inspect(FILE_KEY_MAPPINGS, "🎮 Configuración de Mandos") { txt ->
            try {
                val o = JSONObject(txt)
                val g = o.optJSONObject("global_mappings")?.length() ?: 0
                val p = o.optJSONObject("per_system_mappings")?.length() ?: 0
                g + p
            } catch (_: Exception) { 0 }
        }

        val layInfo = inspect(FILE_CONTROLS_LAYOUT, "📱 Posiciones de Overlays") { txt ->
            try {
                val o = JSONObject(txt)
                o.optJSONObject("layouts")?.length() ?: o.length()
            } catch (_: Exception) { 0 }
        }

        val raInfo = inspect(FILE_RETROACHIEVEMENTS, "🏆 RetroAchievements") { txt ->
            try {
                val o = JSONObject(txt)
                if (o.optString("username", "").isNotBlank()) 1 else 0
            } catch (_: Exception) { 0 }
        }

        val appSettingsInfo = UserConfigExtensions.inspectAppSettings(context, folderUriOrPath)
        val pathsInfo = UserConfigExtensions.inspectPathsConfig(context, folderUriOrPath)
        val recentsInfo = UserConfigExtensions.inspectRecents(context, folderUriOrPath)
        val raCachesInfo = UserConfigExtensions.inspectRaCaches(context, folderUriOrPath)
        val biosInfo = UserConfigExtensions.inspectBiosFolder(context, folderUriOrPath)

        return UserConfigFolderStatus(
            folderDisplayPath = displayPath,
            isCustomSaf = isSaf,
            favorites = favInfo,
            keyMappings = keyInfo,
            controlsLayout = layInfo,
            retroAchievements = raInfo,
            appSettings = appSettingsInfo,
            pathsConfig = pathsInfo,
            recents = recentsInfo,
            raCaches = raCachesInfo,
            biosFolder = biosInfo
        )
    }

    internal fun formatFileSize(bytes: Long): String {
        return when {
            bytes <= 0 -> "0 B"
            bytes < 1024 -> "$bytes B"
            bytes < 1024 * 1024 -> String.format(Locale.US, "%.1f KB", bytes / 1024.0)
            else -> String.format(Locale.US, "%.2f MB", bytes / (1024.0 * 1024.0))
        }
    }

    // =========================================================================
    // 6. COMPARTIR ARCHIVOS (Para enviar por WhatsApp, Telegram, Email, Drive...)
    // =========================================================================

    fun createShareIntent(context: Context, folderUriOrPath: String?): Intent? {
        val urisToShare = arrayListOf<Uri>()
        val shareableFiles = listOf(
            FILE_FAVORITES,
            FILE_KEY_MAPPINGS,
            FILE_CONTROLS_LAYOUT,
            FILE_RETROACHIEVEMENTS,
            FILE_RA_HISTORY,
            FILE_APP_SETTINGS,
            FILE_PATHS_CONFIG,
            FILE_RECENTS,
            FILE_RA_TRANSLATIONS,
            FILE_RA_BADGE_CACHE
        )

        // Si es ruta File estándar:
        val pathOrUri = folderUriOrPath?.trim()?.ifBlank { null }
        if (pathOrUri == null || !pathOrUri.startsWith("content://")) {
            val dir = if (pathOrUri != null) File(pathOrUri) else getDefaultConfigDir()
            for (fn in shareableFiles) {
                val f = File(dir, fn)
                if (f.exists() && f.isFile && f.length() > 0) {
                    try {
                        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", f)
                        urisToShare.add(uri)
                    } catch (e: Exception) {
                        TelemetryLogger.logError("USER_CONFIG", "Error generando URI para compartir $fn", e)
                    }
                }
            }
        } else {
            // SAF Tree:
            val tree = DocumentFile.fromTreeUri(context, Uri.parse(pathOrUri))
            if (tree != null) {
                for (fn in shareableFiles) {
                    val doc = tree.findFile(fn)
                    if (doc != null && doc.exists()) {
                        urisToShare.add(doc.uri)
                    }
                }
            }
        }

        if (urisToShare.isEmpty()) return null

        return if (urisToShare.size == 1) {
            Intent(Intent.ACTION_SEND).apply {
                type = "application/json"
                putExtra(Intent.EXTRA_STREAM, urisToShare[0])
                putExtra(Intent.EXTRA_SUBJECT, "Configuración RetroEMU Deluxe")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        } else {
            Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                type = "application/json"
                putParcelableArrayListExtra(Intent.EXTRA_STREAM, urisToShare)
                putExtra(Intent.EXTRA_SUBJECT, "Configuraciones RetroEMU Deluxe (Favoritos, Mandos, Overlays)")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        }
    }
}
