package com.example

import android.content.Context
import android.net.Uri
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.documentfile.provider.DocumentFile
import kotlinx.coroutines.flow.first
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Extended persistence for the permanent User Config Folder:
 * 1. app_settings.json (General & per-system settings: cores, shaders, overclock, languages, UI, RA toggles)
 * 2. paths_config.json (Primary/secondary ROM roots, custom system folders, save folders)
 * 3. recents.json (Recently played games history)
 * 4. ra_es_translations.json + ra_rom_badge_cache.json (Spanish achievement translations & ROM MD5/RA cache)
 * 5. bios/ (Shared persistent BIOS directory synced bidirectionally with internal filesDir/system/)
 */
object UserConfigExtensions {

    private val DEDICATED_OR_TRANSIENT_KEYS = setOf(
        "favorite_roms",
        "key_mapping_json",
        "per_system_key_mapping_json",
        "hotkey_mappings_json",
        "menu_button_key_code",
        "hotkey_button_key_code",
        "custom_controls_positions_json",
        "recent_roms_json",
        "user_config_folder_uri",
        "ra_username",
        "ra_password",
        "ra_token",
        "ra_user_score",
        "ra_softcore_score",
        "system_game_counts_json",
        "onboarding_completed",
        "has_completed_first_run_scan"
    )

    internal fun isPathPreferenceKey(keyName: String): Boolean {
        if (keyName == "user_config_folder_uri") return false
        return keyName == "roms_root_path" ||
            keyName == "secondary_roms_root_path" ||
            keyName == "custom_system_folders_json" ||
            keyName.endsWith("_folder_uri") ||
            keyName.endsWith("_saves_folder_uri")
    }

    internal fun isAppSettingPreferenceKey(keyName: String): Boolean {
        return keyName !in DEDICATED_OR_TRANSIENT_KEYS && !isPathPreferenceKey(keyName)
    }

    private fun serializePrefMap(
        entries: Map<androidx.datastore.preferences.core.Preferences.Key<*>, Any>,
        predicate: (String) -> Boolean
    ): JSONObject {
        val prefsObj = JSONObject()
        for ((key, value) in entries.entries.sortedBy { it.key.name }) {
            val name = key.name
            if (!predicate(name)) continue
            val item = JSONObject()
            when (value) {
                is Boolean -> {
                    item.put("t", "B")
                    item.put("v", value)
                }
                is Int -> {
                    item.put("t", "I")
                    item.put("v", value)
                }
                is Float -> {
                    item.put("t", "F")
                    item.put("v", value.toDouble())
                }
                is String -> {
                    item.put("t", "S")
                    item.put("v", value)
                }
                is Set<*> -> {
                    val arr = JSONArray()
                    value.mapNotNull { it as? String }.sorted().forEach { arr.put(it) }
                    item.put("t", "SS")
                    item.put("v", arr)
                }
                else -> continue
            }
            prefsObj.put(name, item)
        }
        return prefsObj
    }

    private fun applyPrefJsonToMutablePrefs(
        prefsObj: JSONObject,
        target: MutablePreferences,
        predicate: (String) -> Boolean
    ): Int {
        var applied = 0
        val keys = prefsObj.keys()
        while (keys.hasNext()) {
            val name = keys.next()
            if (!predicate(name)) continue
            val item = prefsObj.optJSONObject(name) ?: continue
            val type = item.optString("t", "")
            when (type) {
                "B" -> {
                    target[booleanPreferencesKey(name)] = item.optBoolean("v")
                    applied++
                }
                "I" -> {
                    target[intPreferencesKey(name)] = item.optInt("v")
                    applied++
                }
                "F" -> {
                    target[floatPreferencesKey(name)] = item.optDouble("v").toFloat()
                    applied++
                }
                "S" -> {
                    val str = item.optString("v", "")
                    target[stringPreferencesKey(name)] = str
                    applied++
                }
                "SS" -> {
                    val arr = item.optJSONArray("v") ?: JSONArray()
                    val set = LinkedHashSet<String>(arr.length())
                    for (i in 0 until arr.length()) {
                        val s = arr.optString(i, "")
                        if (s.isNotBlank()) set.add(s)
                    }
                    target[stringSetPreferencesKey(name)] = set
                    applied++
                }
            }
        }
        return applied
    }

    // =========================================================================
    // 1. AJUSTES GENERALES Y POR CONSOLA (app_settings.json)
    // =========================================================================

    suspend fun exportAppSettings(
        context: Context,
        folderUriOrPath: String?
    ): Pair<Boolean, String> {
        return try {
            val map = context.dataStore.data.first().asMap()
            val prefsObj = serializePrefMap(map, ::isAppSettingPreferenceKey)
            val root = JSONObject().apply {
                put("app", "RetroEMU")
                put("type", "app_settings")
                put("version", 1)
                put("timestamp", System.currentTimeMillis())
                put("lastModified", SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date()))
                put("count", prefsObj.length())
                put("settings", prefsObj)
            }
            val ok = UserConfigManager.writeTextToConfig(
                context,
                folderUriOrPath,
                UserConfigManager.FILE_APP_SETTINGS,
                root.toString(2)
            )
            if (ok) {
                TelemetryLogger.log("USER_CONFIG", "✓ Guardados ${prefsObj.length()} ajustes en ${UserConfigManager.FILE_APP_SETTINGS}")
                true to "✓ Guardados ${prefsObj.length()} ajustes generales y por consola"
            } else {
                false to "❌ No se pudo escribir ${UserConfigManager.FILE_APP_SETTINGS}"
            }
        } catch (e: Exception) {
            TelemetryLogger.logError("USER_CONFIG", "Error exportando ${UserConfigManager.FILE_APP_SETTINGS}", e)
            false to "❌ Error guardando ajustes: ${e.message}"
        }
    }

    suspend fun importAppSettings(
        context: Context,
        folderUriOrPath: String?
    ): Int {
        val raw = UserConfigManager.readTextFromConfig(
            context,
            folderUriOrPath,
            UserConfigManager.FILE_APP_SETTINGS
        ) ?: return 0
        return try {
            val root = JSONObject(raw.trim())
            val settingsObj = root.optJSONObject("settings") ?: return 0
            var restored = 0
            context.dataStore.edit { mutablePrefs ->
                restored = applyPrefJsonToMutablePrefs(settingsObj, mutablePrefs, ::isAppSettingPreferenceKey)
            }
            val modeItem = settingsObj.optJSONObject("screen_orientation_mode")?.optString("v")
            val lastOriItem = settingsObj.optJSONObject("last_device_orientation")?.optString("v")
            if (!modeItem.isNullOrBlank() || !lastOriItem.isNullOrBlank()) {
                AppPreferences.saveSyncOrientationSettings(context, mode = modeItem, lastOrientation = lastOriItem)
            }
            TelemetryLogger.log("USER_CONFIG", "✓ Restaurados $restored ajustes desde ${UserConfigManager.FILE_APP_SETTINGS}")
            restored
        } catch (e: Exception) {
            TelemetryLogger.logError("USER_CONFIG", "Error importando ${UserConfigManager.FILE_APP_SETTINGS}", e)
            0
        }
    }

    // =========================================================================
    // 2. RUTAS DE ROMS Y PARTIDAS GUARDADAS (paths_config.json)
    // =========================================================================

    suspend fun exportPathsConfig(
        context: Context,
        folderUriOrPath: String?
    ): Pair<Boolean, String> {
        return try {
            val map = context.dataStore.data.first().asMap()
            val pathsObj = serializePrefMap(map, ::isPathPreferenceKey)
            val root = JSONObject().apply {
                put("app", "RetroEMU")
                put("type", "paths_config")
                put("version", 1)
                put("timestamp", System.currentTimeMillis())
                put("lastModified", SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date()))
                put("count", pathsObj.length())
                put("paths", pathsObj)
            }
            val ok = UserConfigManager.writeTextToConfig(
                context,
                folderUriOrPath,
                UserConfigManager.FILE_PATHS_CONFIG,
                root.toString(2)
            )
            if (ok) {
                TelemetryLogger.log("USER_CONFIG", "✓ Guardadas ${pathsObj.length()} rutas en ${UserConfigManager.FILE_PATHS_CONFIG}")
                true to "✓ Guardadas ${pathsObj.length()} rutas de ROMs y partidas"
            } else {
                false to "❌ No se pudo escribir ${UserConfigManager.FILE_PATHS_CONFIG}"
            }
        } catch (e: Exception) {
            TelemetryLogger.logError("USER_CONFIG", "Error exportando ${UserConfigManager.FILE_PATHS_CONFIG}", e)
            false to "❌ Error guardando rutas: ${e.message}"
        }
    }

    suspend fun importPathsConfig(
        context: Context,
        folderUriOrPath: String?
    ): Int {
        val raw = UserConfigManager.readTextFromConfig(
            context,
            folderUriOrPath,
            UserConfigManager.FILE_PATHS_CONFIG
        ) ?: return 0
        return try {
            val root = JSONObject(raw.trim())
            val pathsObj = root.optJSONObject("paths") ?: return 0
            var restored = 0
            context.dataStore.edit { mutablePrefs ->
                restored = applyPrefJsonToMutablePrefs(pathsObj, mutablePrefs, ::isPathPreferenceKey)
            }
            TelemetryLogger.log("USER_CONFIG", "✓ Restauradas $restored rutas desde ${UserConfigManager.FILE_PATHS_CONFIG}")
            restored
        } catch (e: Exception) {
            TelemetryLogger.logError("USER_CONFIG", "Error importando ${UserConfigManager.FILE_PATHS_CONFIG}", e)
            0
        }
    }

    // =========================================================================
    // 3. HISTORIAL DE JUEGOS RECIENTES (recents.json)
    // =========================================================================

    fun exportRecents(
        context: Context,
        folderUriOrPath: String?,
        recentsJson: String?
    ): Pair<Boolean, String> {
        return try {
            val arr = if (!recentsJson.isNullOrBlank()) {
                runCatching { JSONArray(recentsJson) }.getOrDefault(JSONArray())
            } else {
                JSONArray()
            }
            val root = JSONObject().apply {
                put("app", "RetroEMU")
                put("type", "recents")
                put("version", 1)
                put("timestamp", System.currentTimeMillis())
                put("lastModified", SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date()))
                put("count", arr.length())
                put("recents", arr)
            }
            val ok = UserConfigManager.writeTextToConfig(
                context,
                folderUriOrPath,
                UserConfigManager.FILE_RECENTS,
                root.toString(2)
            )
            if (ok) {
                TelemetryLogger.log("USER_CONFIG", "✓ Guardados ${arr.length()} juegos recientes en ${UserConfigManager.FILE_RECENTS}")
                true to "✓ Guardados ${arr.length()} juegos recientes"
            } else {
                false to "❌ No se pudo escribir ${UserConfigManager.FILE_RECENTS}"
            }
        } catch (e: Exception) {
            TelemetryLogger.logError("USER_CONFIG", "Error exportando ${UserConfigManager.FILE_RECENTS}", e)
            false to "❌ Error guardando recientes: ${e.message}"
        }
    }

    fun importRecents(
        context: Context,
        folderUriOrPath: String?
    ): String? {
        val raw = UserConfigManager.readTextFromConfig(
            context,
            folderUriOrPath,
            UserConfigManager.FILE_RECENTS
        ) ?: return null
        return try {
            val trimmed = raw.trim()
            if (trimmed.startsWith("[")) {
                JSONArray(trimmed).toString()
            } else {
                val root = JSONObject(trimmed)
                val arr = root.optJSONArray("recents") ?: return null
                arr.toString()
            }
        } catch (e: Exception) {
            TelemetryLogger.logError("USER_CONFIG", "Error importando ${UserConfigManager.FILE_RECENTS}", e)
            null
        }
    }

    // =========================================================================
    // 4. CACHÉS DE LOGROS (ra_es_translations.json + ra_rom_badge_cache.json)
    // =========================================================================

    fun exportRaCaches(
        context: Context,
        folderUriOrPath: String?
    ): Pair<Boolean, String> {
        return try {
            val txCount = RaTranslationManager.exportCacheToUserFolder(context, folderUriOrPath)
            val badgeCount = RaRomCacheManager.exportCacheToUserFolder(context, folderUriOrPath)
            if (txCount >= 0 || badgeCount >= 0) {
                val txSafe = txCount.coerceAtLeast(0)
                val badgeSafe = badgeCount.coerceAtLeast(0)
                true to "✓ Cachés RA guardadas ($txSafe traducciones · $badgeSafe ROMs escaneadas)"
            } else {
                false to "❌ No se pudieron guardar las cachés de RetroAchievements"
            }
        } catch (e: Exception) {
            TelemetryLogger.logError("USER_CONFIG", "Error exportando cachés RA", e)
            false to "❌ Error guardando cachés RA: ${e.message}"
        }
    }

    fun importRaCaches(
        context: Context,
        folderUriOrPath: String?
    ): Pair<Int, Map<String, RaRomBadgeSummary>> {
        val txCount = RaTranslationManager.importCacheFromUserFolder(context, folderUriOrPath)
        val badges = RaRomCacheManager.importCacheFromUserFolder(context, folderUriOrPath)
        return txCount to badges
    }

    // =========================================================================
    // 5. CARPETA DE BIOS COMPARTIDA (bios/)
    // =========================================================================

    data class BiosSyncSummary(
        val copiedFiles: Int,
        val skippedFiles: Int,
        val totalFiles: Int,
        val totalBytes: Long
    )

    private fun resolveDirectBiosDir(folderUriOrPath: String?): File? {
        val pathOrUri = folderUriOrPath?.trim()?.ifBlank { null }
        if (pathOrUri != null && pathOrUri.startsWith("content://")) return null
        val base = if (pathOrUri != null) File(pathOrUri) else UserConfigManager.getDefaultConfigDir()
        return File(base, UserConfigManager.DIR_BIOS)
    }

    private fun findOrCreateSafSubdir(parent: DocumentFile, name: String, create: Boolean): DocumentFile? {
        val existing = parent.findFile(name)
        if (existing != null && existing.isDirectory) return existing
        return if (create) parent.createDirectory(name) else null
    }

    private fun syncFileTreeToSaf(
        context: Context,
        srcDir: File,
        destDocDir: DocumentFile,
        counters: IntArray // [copied, skipped, total]
    ): Long {
        var bytes = 0L
        val children = srcDir.listFiles() ?: return 0L
        for (child in children) {
            if (child.name.startsWith(".")) continue
            if (child.isDirectory) {
                val subDoc = findOrCreateSafSubdir(destDocDir, child.name, create = true) ?: continue
                bytes += syncFileTreeToSaf(context, child, subDoc, counters)
            } else if (child.isFile && child.length() > 0L) {
                counters[2]++
                bytes += child.length()
                val existing = destDocDir.findFile(child.name)
                if (existing != null && existing.isFile && existing.length() == child.length()) {
                    counters[1]++
                    continue
                }
                val targetDoc = existing ?: destDocDir.createFile("application/octet-stream", child.name) ?: continue
                runCatching {
                    context.contentResolver.openOutputStream(targetDoc.uri, "wt")?.use { out ->
                        child.inputStream().buffered().use { it.copyTo(out) }
                    }
                    counters[0]++
                }
            }
        }
        return bytes
    }

    private fun syncSafTreeToFile(
        context: Context,
        srcDocDir: DocumentFile,
        destDir: File,
        counters: IntArray // [copied, skipped, total]
    ): Long {
        if (!destDir.exists()) destDir.mkdirs()
        var bytes = 0L
        for (child in srcDocDir.listFiles()) {
            val name = child.name ?: continue
            if (name.startsWith(".")) continue
            if (child.isDirectory) {
                bytes += syncSafTreeToFile(context, child, File(destDir, name), counters)
            } else if (child.isFile && child.length() > 0L) {
                counters[2]++
                bytes += child.length()
                val destFile = File(destDir, name)
                if (destFile.exists() && destFile.length() == child.length()) {
                    counters[1]++
                    continue
                }
                runCatching {
                    context.contentResolver.openInputStream(child.uri)?.use { input ->
                        destFile.outputStream().buffered().use { out -> input.copyTo(out) }
                    }
                    counters[0]++
                }
            }
        }
        return bytes
    }

    private fun syncDirectFileTrees(
        srcDir: File,
        destDir: File,
        counters: IntArray // [copied, skipped, total]
    ): Long {
        if (!srcDir.exists() || !srcDir.isDirectory) return 0L
        if (!destDir.exists()) destDir.mkdirs()
        var bytes = 0L
        val children = srcDir.listFiles() ?: return 0L
        for (child in children) {
            if (child.name.startsWith(".")) continue
            if (child.isDirectory) {
                bytes += syncDirectFileTrees(child, File(destDir, child.name), counters)
            } else if (child.isFile && child.length() > 0L) {
                counters[2]++
                bytes += child.length()
                val destFile = File(destDir, child.name)
                if (destFile.exists() && destFile.length() == child.length()) {
                    counters[1]++
                    continue
                }
                runCatching {
                    child.copyTo(destFile, overwrite = true)
                    counters[0]++
                }
            }
        }
        return bytes
    }

    fun exportBiosFolder(
        context: Context,
        folderUriOrPath: String?
    ): Pair<Boolean, String> {
        return try {
            val internalSysDir = BiosManager.getSystemDir(context)
            val counters = IntArray(3)
            val directBiosDir = resolveDirectBiosDir(folderUriOrPath)
            val totalBytes = if (directBiosDir != null) {
                if (!directBiosDir.exists()) directBiosDir.mkdirs()
                syncDirectFileTrees(internalSysDir, directBiosDir, counters)
            } else {
                val tree = DocumentFile.fromTreeUri(context, Uri.parse(folderUriOrPath!!))
                    ?: return false to "❌ No se pudo acceder a la carpeta SAF de usuario"
                val biosDoc = findOrCreateSafSubdir(tree, UserConfigManager.DIR_BIOS, create = true)
                    ?: return false to "❌ No se pudo crear la subcarpeta bios/"
                syncFileTreeToSaf(context, internalSysDir, biosDoc, counters)
            }
            val copied = counters[0]
            val total = counters[2]
            if (total == 0) {
                true to "ℹ️ No hay archivos BIOS instalados para copiar aún"
            } else {
                TelemetryLogger.log("USER_CONFIG", "✓ BIOS sincronizadas a carpeta de usuario: $copied nuevas, $total totales (${UserConfigManager.formatFileSize(totalBytes)})")
                true to "✓ BIOS sincronizadas en bios/ ($copied nuevas · $total archivos · ${UserConfigManager.formatFileSize(totalBytes)})"
            }
        } catch (e: Exception) {
            TelemetryLogger.logError("USER_CONFIG", "Error exportando carpeta bios/", e)
            false to "❌ Error copiando BIOS: ${e.message}"
        }
    }

    fun importBiosFolder(
        context: Context,
        folderUriOrPath: String?
    ): BiosSyncSummary {
        return try {
            val internalSysDir = BiosManager.getSystemDir(context)
            val counters = IntArray(3)
            val directBiosDir = resolveDirectBiosDir(folderUriOrPath)
            val totalBytes = if (directBiosDir != null) {
                if (!directBiosDir.exists() || !directBiosDir.isDirectory) {
                    return BiosSyncSummary(0, 0, 0, 0L)
                }
                syncDirectFileTrees(directBiosDir, internalSysDir, counters)
            } else {
                val tree = DocumentFile.fromTreeUri(context, Uri.parse(folderUriOrPath!!))
                    ?: return BiosSyncSummary(0, 0, 0, 0L)
                val biosDoc = findOrCreateSafSubdir(tree, UserConfigManager.DIR_BIOS, create = false)
                    ?: return BiosSyncSummary(0, 0, 0, 0L)
                syncSafTreeToFile(context, biosDoc, internalSysDir, counters)
            }
            if (counters[0] > 0) {
                TelemetryLogger.log("USER_CONFIG", "✓ Restauradas ${counters[0]} BIOS desde carpeta de usuario/bios/ (${counters[2]} totales)")
            }
            BiosSyncSummary(counters[0], counters[1], counters[2], totalBytes)
        } catch (e: Exception) {
            TelemetryLogger.logError("USER_CONFIG", "Error importando carpeta bios/", e)
            BiosSyncSummary(0, 0, 0, 0L)
        }
    }

    // =========================================================================
    // 6. INSPECCIÓN DE ESTADO PARA LA UI (UserConfigSubTab)
    // =========================================================================

    private fun inspectJsonConfigFile(
        context: Context,
        folderUriOrPath: String?,
        fileName: String,
        displayName: String,
        summaryBuilder: (String, Long) -> String
    ): UserConfigManager.ConfigFileInfo {
        val dateFormat = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())
        val (file, doc) = UserConfigManager.getTargetFileOrDoc(context, folderUriOrPath, fileName, createIfMissing = false)
        val exists = (file != null && file.exists() && file.isFile) || (doc != null && doc.exists())
        val size = if (file != null && exists) file.length() else if (doc != null && exists) doc.length() else 0L
        val lastMod = if (file != null && exists) file.lastModified() else if (doc != null && exists) doc.lastModified() else 0L
        val modFormatted = if (lastMod > 0) dateFormat.format(Date(lastMod)) else "No existe"
        val summary = if (!exists) {
            "No creado aún"
        } else {
            val txt = UserConfigManager.readTextFromConfig(context, folderUriOrPath, fileName) ?: ""
            summaryBuilder(txt, size)
        }
        return UserConfigManager.ConfigFileInfo(
            fileName = fileName,
            displayName = displayName,
            exists = exists,
            sizeBytes = size,
            lastModifiedFormatted = modFormatted,
            detailSummary = summary
        )
    }

    fun inspectAppSettings(context: Context, folderUriOrPath: String?): UserConfigManager.ConfigFileInfo {
        return inspectJsonConfigFile(
            context,
            folderUriOrPath,
            UserConfigManager.FILE_APP_SETTINGS,
            "⚙️ Ajustes Generales y por Consola"
        ) { txt, size ->
            val count = runCatching { JSONObject(txt).optJSONObject("settings")?.length() ?: 0 }.getOrDefault(0)
            "$count ajustes guardados (${UserConfigManager.formatFileSize(size)})"
        }
    }

    fun inspectPathsConfig(context: Context, folderUriOrPath: String?): UserConfigManager.ConfigFileInfo {
        return inspectJsonConfigFile(
            context,
            folderUriOrPath,
            UserConfigManager.FILE_PATHS_CONFIG,
            "📂 Rutas de ROMs y Partidas"
        ) { txt, size ->
            val count = runCatching { JSONObject(txt).optJSONObject("paths")?.length() ?: 0 }.getOrDefault(0)
            "$count rutas guardadas (${UserConfigManager.formatFileSize(size)})"
        }
    }

    fun inspectRecents(context: Context, folderUriOrPath: String?): UserConfigManager.ConfigFileInfo {
        return inspectJsonConfigFile(
            context,
            folderUriOrPath,
            UserConfigManager.FILE_RECENTS,
            "🕒 Juegos Recientes"
        ) { txt, size ->
            val count = runCatching {
                val trimmed = txt.trim()
                if (trimmed.startsWith("[")) JSONArray(trimmed).length()
                else JSONObject(trimmed).optJSONArray("recents")?.length() ?: 0
            }.getOrDefault(0)
            "$count juegos recientes (${UserConfigManager.formatFileSize(size)})"
        }
    }

    fun inspectRaCaches(context: Context, folderUriOrPath: String?): UserConfigManager.ConfigFileInfo {
        val dateFormat = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())
        val (txFile, txDoc) = UserConfigManager.getTargetFileOrDoc(context, folderUriOrPath, UserConfigManager.FILE_RA_TRANSLATIONS, false)
        val (bgFile, bgDoc) = UserConfigManager.getTargetFileOrDoc(context, folderUriOrPath, UserConfigManager.FILE_RA_BADGE_CACHE, false)
        val txExists = (txFile != null && txFile.exists() && txFile.isFile) || (txDoc != null && txDoc.exists())
        val bgExists = (bgFile != null && bgFile.exists() && bgFile.isFile) || (bgDoc != null && bgDoc.exists())
        val exists = txExists || bgExists
        val txSize = if (txFile != null && txExists) txFile.length() else if (txDoc != null && txExists) txDoc.length() else 0L
        val bgSize = if (bgFile != null && bgExists) bgFile.length() else if (bgDoc != null && bgExists) bgDoc.length() else 0L
        val totalSize = txSize + bgSize
        val lastMod = maxOf(
            if (txFile != null && txExists) txFile.lastModified() else if (txDoc != null && txExists) txDoc.lastModified() else 0L,
            if (bgFile != null && bgExists) bgFile.lastModified() else if (bgDoc != null && bgExists) bgDoc.lastModified() else 0L
        )
        val txCount = if (txExists) {
            runCatching {
                val raw = UserConfigManager.readTextFromConfig(context, folderUriOrPath, UserConfigManager.FILE_RA_TRANSLATIONS) ?: ""
                JSONObject(raw).optJSONArray("entries")?.length() ?: 0
            }.getOrDefault(0)
        } else 0
        val bgCount = if (bgExists) {
            runCatching {
                val raw = UserConfigManager.readTextFromConfig(context, folderUriOrPath, UserConfigManager.FILE_RA_BADGE_CACHE) ?: ""
                JSONObject(raw).length()
            }.getOrDefault(0)
        } else 0

        return UserConfigManager.ConfigFileInfo(
            fileName = "${UserConfigManager.FILE_RA_TRANSLATIONS} · ${UserConfigManager.FILE_RA_BADGE_CACHE}",
            displayName = "🌐 Caché de Logros (Traducciones y Escaneo)",
            exists = exists,
            sizeBytes = totalSize,
            lastModifiedFormatted = if (lastMod > 0) dateFormat.format(Date(lastMod)) else "No existe",
            detailSummary = if (exists) {
                "$txCount traducciones · $bgCount ROMs verificadas (${UserConfigManager.formatFileSize(totalSize)})"
            } else {
                "No creado aún"
            }
        )
    }

    private fun countFilesInDir(dir: File): Triple<Int, Long, Long> {
        var count = 0
        var bytes = 0L
        var latest = 0L
        val files = dir.listFiles() ?: return Triple(0, 0L, 0L)
        for (f in files) {
            if (f.name.startsWith(".")) continue
            if (f.isDirectory) {
                val (c, b, l) = countFilesInDir(f)
                count += c
                bytes += b
                if (l > latest) latest = l
            } else if (f.isFile && f.length() > 0L) {
                count++
                bytes += f.length()
                if (f.lastModified() > latest) latest = f.lastModified()
            }
        }
        return Triple(count, bytes, latest)
    }

    private fun countFilesInSaf(dir: DocumentFile): Triple<Int, Long, Long> {
        var count = 0
        var bytes = 0L
        var latest = 0L
        for (child in dir.listFiles()) {
            val name = child.name ?: continue
            if (name.startsWith(".")) continue
            if (child.isDirectory) {
                val (c, b, l) = countFilesInSaf(child)
                count += c
                bytes += b
                if (l > latest) latest = l
            } else if (child.isFile && child.length() > 0L) {
                count++
                bytes += child.length()
                if (child.lastModified() > latest) latest = child.lastModified()
            }
        }
        return Triple(count, bytes, latest)
    }

    fun inspectBiosFolder(context: Context, folderUriOrPath: String?): UserConfigManager.ConfigFileInfo {
        val dateFormat = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())
        val directDir = resolveDirectBiosDir(folderUriOrPath)
        val (count, size, latest) = if (directDir != null) {
            if (directDir.exists() && directDir.isDirectory) countFilesInDir(directDir) else Triple(0, 0L, 0L)
        } else {
            val tree = runCatching { DocumentFile.fromTreeUri(context, Uri.parse(folderUriOrPath!!)) }.getOrNull()
            val biosDoc = tree?.let { findOrCreateSafSubdir(it, UserConfigManager.DIR_BIOS, create = false) }
            if (biosDoc != null) countFilesInSaf(biosDoc) else Triple(0, 0L, 0L)
        }
        val exists = count > 0
        return UserConfigManager.ConfigFileInfo(
            fileName = "${UserConfigManager.DIR_BIOS}/",
            displayName = "🧩 Carpeta de BIOS Compartida",
            exists = exists,
            sizeBytes = size,
            lastModifiedFormatted = if (latest > 0) dateFormat.format(Date(latest)) else "Vacía",
            detailSummary = if (exists) {
                "$count archivos BIOS (${UserConfigManager.formatFileSize(size)})"
            } else {
                "Sin BIOS sincronizadas aún"
            }
        )
    }
}
