package com.example

import android.content.Context
import org.json.JSONObject
import java.io.File
import java.util.Locale

data class RaRomBadgeSummary(
    val romKey: String,
    val systemTag: String = "",
    val hash: String = "",
    val matchStatus: RaGameMatchStatus = RaGameMatchStatus.IDLE,
    val statusDetail: String = "",
    val raGameId: Int = 0,
    val raGameTitle: String = "",
    val unlockedCount: Int = 0,
    val totalCount: Int = 0,
    val earnedPoints: Int = 0,
    val totalPoints: Int = 0,
    val isLoggedIn: Boolean = false,
    val updatedAtMs: Long = 0L
)

object RaRomCacheManager {
    private const val CACHE_FILE_NAME = "ra_rom_badge_cache_v1.json"
    private const val MAX_ENTRIES = 1500
    private val lock = Any()

    fun buildRomKey(rom: RomItem, systemTag: String): String {
        val normSys = SystemPathResolver.normalizeSystemId(systemTag).ifBlank {
            systemTag.trim().lowercase(Locale.ROOT)
        }
        val cleanName = File(rom.fileName).name.trim().lowercase(Locale.ROOT)
        return "$normSys|$cleanName|${rom.sizeBytes}"
    }

    fun buildRomKeyFallback(romFileName: String, systemTag: String, sizeBytes: Long): String {
        val normSys = SystemPathResolver.normalizeSystemId(systemTag).ifBlank {
            systemTag.trim().lowercase(Locale.ROOT)
        }
        val cleanName = File(romFileName).name.trim().lowercase(Locale.ROOT)
        return "$normSys|$cleanName|$sizeBytes"
    }

    private fun parseMapFromJson(raw: String): Map<String, RaRomBadgeSummary> {
        if (raw.isBlank()) return emptyMap()
        return try {
            val root = JSONObject(raw)
            val result = LinkedHashMap<String, RaRomBadgeSummary>(root.length())
            val keys = root.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                val obj = root.optJSONObject(k) ?: continue
                val statusName = obj.optString("status", RaGameMatchStatus.IDLE.name)
                val status = runCatching { RaGameMatchStatus.valueOf(statusName) }
                    .getOrDefault(RaGameMatchStatus.IDLE)
                if (status == RaGameMatchStatus.IDLE || status == RaGameMatchStatus.LOADING) continue
                result[k] = RaRomBadgeSummary(
                    romKey = k,
                    systemTag = obj.optString("sys", ""),
                    hash = obj.optString("hash", ""),
                    matchStatus = status,
                    statusDetail = obj.optString("detail", ""),
                    raGameId = obj.optInt("gameId", 0),
                    raGameTitle = obj.optString("title", ""),
                    unlockedCount = obj.optInt("unlocked", 0),
                    totalCount = obj.optInt("total", 0),
                    earnedPoints = obj.optInt("earnedPts", 0),
                    totalPoints = obj.optInt("totalPts", 0),
                    isLoggedIn = obj.optBoolean("loggedIn", false),
                    updatedAtMs = obj.optLong("updatedAt", 0L)
                )
            }
            result
        } catch (_: Exception) {
            emptyMap()
        }
    }

    private fun serializeMapToJson(entries: Map<String, RaRomBadgeSummary>): Pair<String, Int> {
        val trimmed = if (entries.size > MAX_ENTRIES) {
            entries.values
                .sortedByDescending { it.updatedAtMs }
                .take(MAX_ENTRIES)
                .associateBy { it.romKey }
        } else {
            entries
        }
        val root = JSONObject()
        for ((k, v) in trimmed) {
            if (v.matchStatus == RaGameMatchStatus.IDLE ||
                v.matchStatus == RaGameMatchStatus.LOADING ||
                v.matchStatus == RaGameMatchStatus.ERROR
            ) continue
            val obj = JSONObject().apply {
                put("sys", v.systemTag)
                put("hash", v.hash)
                put("status", v.matchStatus.name)
                put("detail", v.statusDetail)
                put("gameId", v.raGameId)
                put("title", v.raGameTitle)
                put("unlocked", v.unlockedCount)
                put("total", v.totalCount)
                put("earnedPts", v.earnedPoints)
                put("totalPts", v.totalPoints)
                put("loggedIn", v.isLoggedIn)
                put("updatedAt", v.updatedAtMs)
            }
            root.put(k, obj)
        }
        return root.toString() to root.length()
    }

    private fun mergeMaps(
        base: Map<String, RaRomBadgeSummary>,
        incoming: Map<String, RaRomBadgeSummary>
    ): Map<String, RaRomBadgeSummary> {
        if (base.isEmpty()) return incoming
        if (incoming.isEmpty()) return base
        val merged = LinkedHashMap<String, RaRomBadgeSummary>(base)
        for ((k, v) in incoming) {
            val existing = merged[k]
            if (existing == null || v.updatedAtMs >= existing.updatedAtMs) {
                merged[k] = v
            }
        }
        return merged
    }

    fun loadAll(context: Context): Map<String, RaRomBadgeSummary> = synchronized(lock) {
        val externalRaw = runCatching {
            UserConfigManager.readTextFromConfig(
                context,
                UserConfigManager.activeUserConfigFolderUri,
                UserConfigManager.FILE_RA_BADGE_CACHE
            )
        }.getOrNull()
        val externalMap = if (!externalRaw.isNullOrBlank()) parseMapFromJson(externalRaw) else emptyMap()

        val file = File(context.filesDir, CACHE_FILE_NAME)
        val internalMap = if (file.exists() && file.isFile) {
            runCatching { parseMapFromJson(file.readText()) }.getOrDefault(emptyMap())
        } else {
            emptyMap()
        }

        val merged = mergeMaps(externalMap, internalMap)
        if (externalMap.isNotEmpty() && internalMap.size < merged.size) {
            runCatching {
                val (json, _) = serializeMapToJson(merged)
                file.writeText(json)
            }
        }
        merged
    }

    fun saveAll(context: Context, entries: Map<String, RaRomBadgeSummary>) = synchronized(lock) {
        try {
            val (json, _) = serializeMapToJson(entries)
            val file = File(context.filesDir, CACHE_FILE_NAME)
            val tmp = File(context.filesDir, "$CACHE_FILE_NAME.tmp")
            tmp.writeText(json)
            if (!tmp.renameTo(file)) {
                file.writeText(json)
                tmp.delete()
            }
            runCatching {
                UserConfigManager.writeTextToConfig(
                    context,
                    UserConfigManager.activeUserConfigFolderUri,
                    UserConfigManager.FILE_RA_BADGE_CACHE,
                    json
                )
            }
        } catch (_: Exception) {
        }
    }

    fun exportCacheToUserFolder(context: Context, folderUriOrPath: String?): Int = synchronized(lock) {
        val file = File(context.filesDir, CACHE_FILE_NAME)
        val internalMap = if (file.exists() && file.isFile) {
            runCatching { parseMapFromJson(file.readText()) }.getOrDefault(emptyMap())
        } else {
            emptyMap()
        }
        val (json, count) = serializeMapToJson(internalMap)
        val ok = UserConfigManager.writeTextToConfig(
            context,
            folderUriOrPath,
            UserConfigManager.FILE_RA_BADGE_CACHE,
            json
        )
        if (ok) count else -1
    }

    fun importCacheFromUserFolder(context: Context, folderUriOrPath: String?): Map<String, RaRomBadgeSummary> = synchronized(lock) {
        val raw = UserConfigManager.readTextFromConfig(
            context,
            folderUriOrPath,
            UserConfigManager.FILE_RA_BADGE_CACHE
        ) ?: return emptyMap()
        val externalMap = parseMapFromJson(raw)
        if (externalMap.isEmpty()) return emptyMap()
        val file = File(context.filesDir, CACHE_FILE_NAME)
        val internalMap = if (file.exists() && file.isFile) {
            runCatching { parseMapFromJson(file.readText()) }.getOrDefault(emptyMap())
        } else {
            emptyMap()
        }
        val merged = mergeMaps(internalMap, externalMap)
        runCatching {
            val (json, _) = serializeMapToJson(merged)
            file.writeText(json)
        }
        merged
    }
}
