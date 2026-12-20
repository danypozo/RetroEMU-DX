package com.example

import android.content.Context
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.concurrent.ConcurrentHashMap

data class RaAchievementTranslation(
    val id: Int,
    val titleEs: String,
    val descriptionEs: String,
    val sourceSignature: String
)

object RaTranslationManager {
    private const val TAG = "RaTranslationManager"
    private const val CACHE_FILE_NAME = "ra_es_translations_v1.json"
    private const val PRIMARY_TIMEOUT_MS = 25_000L
    private const val FALLBACK_TIMEOUT_MS = 35_000L
    private const val BATCH_SIZE = 12

    private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
    private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
    private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
        "unavailable",
        "overloaded",
        "high demand",
        "resource exhausted",
        "resource_exhausted",
        "quota",
        "rate limit",
        "too many requests",
        "deadline exceeded"
    )

    private val cacheLock = Any()
    private val translateMutex = Mutex()

    @Volatile
    private var cacheLoaded = false
    private val byIdCache = ConcurrentHashMap<Int, RaAchievementTranslation>()
    private val byTextCache = ConcurrentHashMap<String, RaAchievementTranslation>()

    private val translationSchema = Schema.obj(
        properties = mapOf(
            "translations" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "id" to Schema.integer(description = "Numeric ID of the achievement from the input"),
                        "titleEs" to Schema.string(description = "Natural Castilian Spanish translation of the achievement title"),
                        "descriptionEs" to Schema.string(description = "Clear, concise Castilian Spanish translation explaining what the player must do")
                    )
                ),
                description = "List of translated achievements"
            )
        )
    )

    private val translationSystemInstruction = content {
        text(
            "Eres un traductor experto en videojuegos retro y RetroAchievements. " +
                "Traduce títulos y descripciones de logros del inglés al castellano (español de España) " +
                "de forma natural, clara y precisa para que el jugador entienda exactamente qué debe hacer. " +
                "Conserva nombres propios de personajes, niveles, objetos icónicos o modos cuando sea lo habitual en español, " +
                "mantén las cifras exactas y no inventes requisitos."
        )
    }

    private fun createModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = translationSchema
                maxOutputTokens = 8192
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = translationSystemInstruction
        )

    private val primaryModel: GenerativeModel by lazy {
        createModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.LOW)
    }

    private val fallbackModel: GenerativeModel by lazy {
        createModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL)
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    private fun signatureFor(title: String, description: String): String {
        return "${title.trim()}||${description.trim()}"
    }

    internal fun resetCacheForTests() {
        synchronized(cacheLock) {
            byIdCache.clear()
            byTextCache.clear()
            cacheLoaded = false
        }
    }

    private fun loadEntriesFromJson(raw: String): Int {
        var loaded = 0
        runCatching {
            val root = JSONObject(raw)
            val arr = root.optJSONArray("entries") ?: JSONArray()
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val id = o.optInt("id", 0)
                val titleEs = o.optString("titleEs", "").trim()
                val descEs = o.optString("descriptionEs", "").trim()
                val sig = o.optString("sig", "").trim()
                if (titleEs.isNotEmpty() && sig.isNotEmpty()) {
                    val item = RaAchievementTranslation(
                        id = id,
                        titleEs = titleEs,
                        descriptionEs = descEs,
                        sourceSignature = sig
                    )
                    if (id > 0) byIdCache[id] = item
                    byTextCache[sig] = item
                    loaded++
                }
            }
        }.onFailure { e ->
            Log.w(TAG, "Could not parse translation cache JSON: ${e.message}")
        }
        return loaded
    }

    private fun buildCacheJson(): Pair<String, Int> {
        val arr = JSONArray()
        val seen = HashSet<String>()
        for (item in byIdCache.values) {
            val key = "${item.id}|${item.sourceSignature}"
            if (seen.add(key)) {
                arr.put(
                    JSONObject().apply {
                        put("id", item.id)
                        put("titleEs", item.titleEs)
                        put("descriptionEs", item.descriptionEs)
                        put("sig", item.sourceSignature)
                    }
                )
            }
        }
        for (item in byTextCache.values) {
            val key = "${item.id}|${item.sourceSignature}"
            if (seen.add(key)) {
                arr.put(
                    JSONObject().apply {
                        put("id", item.id)
                        put("titleEs", item.titleEs)
                        put("descriptionEs", item.descriptionEs)
                        put("sig", item.sourceSignature)
                    }
                )
            }
        }
        val root = JSONObject().apply {
            put("version", 1)
            put("count", arr.length())
            put("entries", arr)
        }
        return root.toString() to arr.length()
    }

    private fun ensureCacheLoaded(context: Context) {
        if (cacheLoaded) return
        synchronized(cacheLock) {
            if (cacheLoaded) return
            val externalRaw = runCatching {
                UserConfigManager.readTextFromConfig(
                    context,
                    UserConfigManager.activeUserConfigFolderUri,
                    UserConfigManager.FILE_RA_TRANSLATIONS
                )
            }.getOrNull()
            if (!externalRaw.isNullOrBlank()) {
                loadEntriesFromJson(externalRaw)
            }
            val file = File(context.filesDir, CACHE_FILE_NAME)
            if (file.exists() && file.isFile) {
                runCatching { loadEntriesFromJson(file.readText()) }
            }
            cacheLoaded = true
        }
    }

    private fun persistCache(context: Context) {
        synchronized(cacheLock) {
            runCatching {
                val (json, _) = buildCacheJson()
                File(context.filesDir, CACHE_FILE_NAME).writeText(json)
                runCatching {
                    UserConfigManager.writeTextToConfig(
                        context,
                        UserConfigManager.activeUserConfigFolderUri,
                        UserConfigManager.FILE_RA_TRANSLATIONS,
                        json
                    )
                }
            }.onFailure { e ->
                Log.w(TAG, "Could not persist translation cache: ${e.message}")
            }
        }
    }

    fun exportCacheToUserFolder(context: Context, folderUriOrPath: String?): Int {
        ensureCacheLoaded(context)
        return synchronized(cacheLock) {
            val (json, count) = buildCacheJson()
            val ok = UserConfigManager.writeTextToConfig(
                context,
                folderUriOrPath,
                UserConfigManager.FILE_RA_TRANSLATIONS,
                json
            )
            if (ok) count else -1
        }
    }

    fun importCacheFromUserFolder(context: Context, folderUriOrPath: String?): Int {
        ensureCacheLoaded(context)
        val raw = UserConfigManager.readTextFromConfig(
            context,
            folderUriOrPath,
            UserConfigManager.FILE_RA_TRANSLATIONS
        ) ?: return 0
        return synchronized(cacheLock) {
            val loaded = loadEntriesFromJson(raw)
            if (loaded > 0) {
                runCatching {
                    val (json, _) = buildCacheJson()
                    File(context.filesDir, CACHE_FILE_NAME).writeText(json)
                }
            }
            loaded
        }
    }

    internal fun parseAndStoreBatch(
        context: Context,
        batch: List<RaGameAchievementItem>,
        jsonString: String
    ): Int {
        if (jsonString.isBlank()) {
            throw IllegalStateException("La respuesta de traducción llegó vacía.")
        }
        val root = JSONObject(jsonString)
        val outArr = root.optJSONArray("translations")
            ?: throw IllegalStateException("Formato inesperado al traducir logros.")

        val batchById = batch.associateBy { it.id }
        var storedCount = 0
        for (i in 0 until outArr.length()) {
            val obj = outArr.optJSONObject(i) ?: continue
            val id = obj.optInt("id", 0)
            val titleEs = obj.optString("titleEs", "").trim()
            val descEs = obj.optString("descriptionEs", "").trim()
            val source = batchById[id] ?: batch.getOrNull(i) ?: continue
            if (titleEs.isNotBlank()) {
                val sig = signatureFor(source.title, source.description)
                val entry = RaAchievementTranslation(
                    id = source.id,
                    titleEs = titleEs,
                    descriptionEs = descEs.ifBlank { source.description },
                    sourceSignature = sig
                )
                if (source.id > 0) byIdCache[source.id] = entry
                byTextCache[sig] = entry
                storedCount++
            }
        }
        if (storedCount == 0 && batch.isNotEmpty()) {
            throw IllegalStateException("No se recibieron traducciones válidas en el lote.")
        }
        persistCache(context)
        return storedCount
    }

    fun getCachedForAchievement(
        context: Context,
        id: Int,
        title: String,
        description: String
    ): RaAchievementTranslation? {
        ensureCacheLoaded(context)
        val sig = signatureFor(title, description)
        if (id > 0) {
            val byId = byIdCache[id]
            if (byId != null && byId.sourceSignature == sig) {
                return byId
            }
        }
        return byTextCache[sig]
    }

    fun applyCachedTranslations(
        context: Context,
        items: List<RaGameAchievementItem>
    ): List<RaGameAchievementItem> {
        if (items.isEmpty()) return items
        ensureCacheLoaded(context)
        return items.map { ach ->
            if (ach.titleEs.isNotBlank()) {
                ach
            } else {
                val cached = getCachedForAchievement(context, ach.id, ach.title, ach.description)
                if (cached != null) {
                    ach.copy(
                        titleEs = cached.titleEs,
                        descriptionEs = cached.descriptionEs
                    )
                } else {
                    ach
                }
            }
        }
    }

    suspend fun translateAchievements(
        context: Context,
        gameTitle: String,
        items: List<RaGameAchievementItem>,
        onBatchTranslated: ((List<RaGameAchievementItem>) -> Unit)? = null
    ): Result<List<RaGameAchievementItem>> = withContext(Dispatchers.IO) {
        if (items.isEmpty()) return@withContext Result.success(items)
        ensureCacheLoaded(context)

        val preApplied = applyCachedTranslations(context, items)
        val missing = preApplied.filter { it.titleEs.isBlank() && it.title.isNotBlank() }
        if (missing.isEmpty()) {
            return@withContext Result.success(preApplied)
        }

        translateMutex.withLock {
            try {
                val refreshed = applyCachedTranslations(context, items)
                val stillMissing = refreshed.filter { it.titleEs.isBlank() && it.title.isNotBlank() }
                if (stillMissing.isEmpty()) {
                    return@withLock Result.success(refreshed)
                }

                val batches = stillMissing.chunked(BATCH_SIZE)
                for (batch in batches) {
                    currentCoroutineContext().ensureActive()
                    val inputArr = JSONArray()
                    for (ach in batch) {
                        inputArr.put(
                            JSONObject().apply {
                                put("id", ach.id)
                                put("title", ach.title)
                                put("description", ach.description)
                            }
                        )
                    }

                    val prompt = buildString {
                        if (gameTitle.isNotBlank()) {
                            append("Juego: ").append(gameTitle).append('\n')
                        }
                        append("Traduce al castellano los siguientes logros de RetroAchievements (devuelve exactamente los mismos 'id'):\n")
                        append(inputArr.toString())
                    }

                    val jsonString = runWithFallback { model ->
                        val buffer = StringBuilder()
                        model.generateContentStream(prompt).collect { chunk ->
                            buffer.append(chunk.text.orEmpty())
                        }
                        buffer.toString()
                    }

                    parseAndStoreBatch(context, batch, jsonString)
                    val updated = applyCachedTranslations(context, items)
                    if (onBatchTranslated != null) {
                        withContext(Dispatchers.Main) {
                            onBatchTranslated.invoke(updated)
                        }
                    }
                }

                Result.success(applyCachedTranslations(context, items))
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Achievement translation timed out", e)
                TelemetryLogger.logError("RA_TRANSLATE", "Tiempo de espera agotado al traducir logros.", e)
                Result.failure(IllegalStateException("Tiempo de espera agotado al traducir logros. Inténtalo de nuevo."))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Achievement translation failed", e)
                TelemetryLogger.logError("RA_TRANSLATE", "Error traduciendo logros: ${e.message}", e)
                Result.failure(e)
            }
        }
    }

    suspend fun translateSingleAchievement(
        context: Context,
        gameTitle: String,
        title: String,
        description: String
    ): Result<RaAchievementTranslation> {
        val cached = getCachedForAchievement(context, 0, title, description)
        if (cached != null) return Result.success(cached)

        val tempItem = RaGameAchievementItem(
            id = -1,
            title = title,
            description = description,
            points = 0,
            unlocked = false,
            unlockedHardcore = false
        )
        return translateAchievements(context, gameTitle, listOf(tempItem)).mapCatching { translatedList ->
            val first = translatedList.firstOrNull()
                ?: throw IllegalStateException("No se obtuvo traducción.")
            RaAchievementTranslation(
                id = 0,
                titleEs = first.titleEs.ifBlank { title },
                descriptionEs = first.descriptionEs.ifBlank { description },
                sourceSignature = signatureFor(title, description)
            )
        }
    }
}
