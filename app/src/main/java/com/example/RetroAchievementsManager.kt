package com.example

import androidx.annotation.Keep
import com.aistudio.sega32x.emulator.BuildConfig
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.FormBody
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject

sealed class RaEvent {
    data class GameLoaded(
        val gameId: Int,
        val title: String,
        val unlockedCount: Int,
        val totalCount: Int,
        val hash: String = ""
    ) : RaEvent()

    data class GameLoadFailed(
        val errorCode: Int,
        val hash: String,
        val message: String
    ) : RaEvent()

    data class AchievementTriggered(
        val title: String,
        val description: String,
        val points: Int,
        val isHardcore: Boolean
    ) : RaEvent()

    data class GameCompleted(
        val title: String,
        val isHardcore: Boolean
    ) : RaEvent()

    data class ResetRequired(val message: String) : RaEvent()
    data class ServerError(val message: String) : RaEvent()
    data class EmulatorWarning(
        val warningId: Int,
        val title: String,
        val message: String,
        val isHardcore: Boolean
    ) : RaEvent()
}

data class RaLoginResult(
    val success: Boolean,
    val username: String = "",
    val token: String = "",
    val score: Int = 0,
    val softcoreScore: Int = 0,
    val errorMessage: String? = null
)

@Keep
object RetroAchievementsManager {

    private const val RA_API_URL = "https://retroachievements.org/dorequest.php"
    private val RA_USER_AGENT: String = "RetroEmuDX/${BuildConfig.VERSION_NAME} (Android; rcheevos/12.5.0)"

    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .writeTimeout(15, TimeUnit.SECONDS)
            .build()
    }

    @Volatile
    private var nativeBridge: NativeLibretro? = null

    private val _events = MutableSharedFlow<RaEvent>(extraBufferCapacity = 32)
    val events: SharedFlow<RaEvent> = _events.asSharedFlow()

    fun registerNativeBridge(bridge: NativeLibretro) {
        nativeBridge = bridge
    }

    suspend fun loginWithPassword(username: String, password: String): RaLoginResult = withContext(Dispatchers.IO) {
        val cleanUser = username.trim()
        if (cleanUser.isEmpty() || password.isEmpty()) {
            return@withContext RaLoginResult(
                success = false,
                errorMessage = "Introduce tu usuario y contraseña de RetroAchievements."
            )
        }
        try {
            val formBody = FormBody.Builder()
                .add("r", "login")
                .add("u", cleanUser)
                .add("p", password)
                .build()
            val request = Request.Builder()
                .url(RA_API_URL)
                .header("User-Agent", RA_USER_AGENT)
                .post(formBody)
                .build()

            httpClient.newCall(request).execute().use { response ->
                val rawBody = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val serverMsg = runCatching { JSONObject(rawBody).optString("Error") }
                        .getOrNull()
                        ?.takeIf { it.isNotBlank() }
                    return@withContext RaLoginResult(
                        success = false,
                        errorMessage = serverMsg ?: "Error HTTP ${response.code} al conectar con RetroAchievements."
                    )
                }
                val json = JSONObject(rawBody)
                val ok = json.optBoolean("Success", false)
                if (!ok) {
                    val err = json.optString("Error").ifBlank { "Usuario o contraseña incorrectos." }
                    return@withContext RaLoginResult(success = false, errorMessage = err)
                }
                val verifiedUser = json.optString("User").ifBlank { cleanUser }
                val token = json.optString("Token")
                val score = json.optInt("Score", 0)
                val softcoreScore = json.optInt("SoftcoreScore", 0)
                if (token.isBlank()) {
                    return@withContext RaLoginResult(
                        success = false,
                        errorMessage = "RetroAchievements no devolvió un token de sesión válido."
                    )
                }
                RaLoginResult(
                    success = true,
                    username = verifiedUser,
                    token = token,
                    score = score,
                    softcoreScore = softcoreScore
                )
            }
        } catch (e: Exception) {
            RaLoginResult(
                success = false,
                errorMessage = "Error de red: ${e.localizedMessage ?: "sin conexión"}"
            )
        }
    }

    fun consoleIdForSystemTag(systemTag: String?): Int {
        val raw = systemTag?.trim()?.uppercase().orEmpty()
        if (raw.isEmpty()) return 0
        val direct = when (raw) {
            "MD", "GENESIS", "MEGADRIVE", "MEGA DRIVE", "SEGA GENESIS", "SEGA MEGA DRIVE", "MEGADRIVE_MSU", "MD_MSU", "MSUMD", "GENESIS_MSU" -> 1
            "N64", "NINTENDO 64", "NINTENDO64", "NINTENDO_64" -> 2
            "SNES", "SUPER NINTENDO", "SUPER_NINTENDO", "SUPERNINTENDO", "SFC", "MSU1", "SNES_MSU1", "SNES MSU-1", "SATELLAVIEW", "BSX", "BS-X", "SUFAMI", "SUFAMI TURBO", "SUFAMI_TURBO" -> 3
            "GB", "DMG", "GAME BOY", "GAMEBOY", "GAME_BOY", "NINTENDO GAME BOY" -> 4
            "GBA", "GAME BOY ADVANCE", "GAMEBOY ADVANCE", "GAME_BOY_ADVANCE", "GAMEBOYADVANCE", "NINTENDO GAME BOY ADVANCE" -> 5
            "GBC", "GAME BOY COLOR", "GAMEBOY COLOR", "GAME_BOY_COLOR", "GAMEBOYCOLOR", "NINTENDO GAME BOY COLOR" -> 6
            "NES", "FAMICOM", "FC", "NINTENDO", "NINTENDO ENTERTAINMENT SYSTEM" -> 7
            "PCE", "PC ENGINE", "PC_ENGINE", "PCENGINE", "TURBOGRAFX-16", "TURBOGRAFX16", "TG16", "SGX", "SUPERGRAFX", "SUPER GRAFX" -> 8
            "SEGACD", "SEGA CD", "SEGA_CD", "SCD", "MEGACD", "MEGA CD", "MEGA-CD" -> 9
            "32X", "SEGA32X", "SEGA 32X", "SEGA_32X" -> 10
            "SMS", "MASTERSYSTEM", "MASTER SYSTEM", "MASTER_SYSTEM", "SEGA MASTER SYSTEM" -> 11
            "PSX", "PS1", "PS", "PLAYSTATION", "PLAYSTATION 1", "SONY PLAYSTATION" -> 12
            "LYNX", "ATARI_LYNX", "ATARI LYNX", "ATARILYNX" -> 13
            "NGP", "NGPC", "NEO GEO POCKET", "NEOGEO POCKET", "NEO_GEO_POCKET", "NEO GEO POCKET COLOR", "NEOGEO POCKET COLOR", "NEO_GEO_POCKET_COLOR" -> 14
            "GG", "GAMEGEAR", "GAME GEAR", "GAME_GEAR", "SEGA GAME GEAR" -> 15
            "GC", "GCHD", "NGC", "GAMECUBE", "GAMECUBE HD", "GAMECUBE_HD", "NINTENDO GAMECUBE" -> 16
            "NDS", "DS", "NINTENDO DS", "NINTENDO_DS", "NINTENDODS" -> 18
            "WII", "NINTENDO WII", "NINTENDO_WII", "NINTENDOWII" -> 19
            "ATARI2600", "ATARI 2600", "ATARI_2600", "A2600" -> 25
            "CPS1", "CPS-1", "CPS2", "CPS-2", "CPS3", "CPS-3", "NEOGEO", "NEO GEO", "NEO_GEO", "SNK NEO GEO", "NAOMI", "SEGA NAOMI", "NAOMI2", "NAOMI 2", "SEGA NAOMI 2", "ATOMISWAVE", "TRIFORCE", "SEGA TRIFORCE", "ARCADE", "FBNEO", "MAME" -> 27
            "SG1000", "SG-1000", "SG_1000", "SEGA SG-1000" -> 33
            "SATURN", "SS", "SEGA SATURN", "SEGA_SATURN" -> 39
            "DREAMCAST", "DC", "SEGA DREAMCAST", "SEGA_DREAMCAST" -> 40
            "PSP", "SONY PSP", "SONY_PSP", "PLAYSTATION PORTABLE", "PLAYSTATION_PORTABLE" -> 41
            "ATARI5200", "ATARI 5200", "ATARI_5200", "A5200" -> 50
            "ATARI7800", "ATARI 7800", "ATARI_7800", "A7800" -> 51
            "WS", "WSC", "WSWAN", "WSWANC", "WONDERSWAN", "WONDERSWAN COLOR", "WONDERSWAN_COLOR" -> 53
            "NEOCD", "NEOGEOCD", "NEO GEO CD", "NEO_GEO_CD", "NEOGEO CD", "SNK NEO GEO CD", "NGCD" -> 56
            "3DS", "N3DS", "NINTENDO 3DS", "NINTENDO_3DS" -> 62
            "PCECD", "PCENGINECD", "PC ENGINE CD", "PC_ENGINE_CD", "PCE-CD", "TURBOGRAFX-CD", "TGCD" -> 76
            else -> 0
        }
        if (direct > 0) return direct
        val normalized = SystemPathResolver.normalizeSystemId(raw).uppercase()
        if (normalized.isNotEmpty() && normalized != raw) {
            return when (normalized) {
                "MEGADRIVE", "GENESIS", "MD", "MEGADRIVE_MSU" -> 1
                "N64" -> 2
                "SNES", "SNES_MSU1", "SATELLAVIEW", "SUFAMI" -> 3
                "GB" -> 4
                "GBA" -> 5
                "GBC" -> 6
                "NES" -> 7
                "PCE", "SGX" -> 8
                "SEGACD" -> 9
                "SEGA32X", "32X" -> 10
                "MASTERSYSTEM", "SMS" -> 11
                "PSX" -> 12
                "LYNX" -> 13
                "NGP", "NGPC" -> 14
                "GAMEGEAR", "GG" -> 15
                "GC", "GCHD" -> 16
                "NDS" -> 18
                "WII" -> 19
                "ATARI2600" -> 25
                "CPS1", "CPS2", "CPS3", "NEOGEO", "NAOMI", "NAOMI2", "ATOMISWAVE", "TRIFORCE", "ARCADE" -> 27
                "SG1000" -> 33
                "SATURN" -> 39
                "DREAMCAST" -> 40
                "PSP" -> 41
                "ATARI5200" -> 50
                "ATARI7800" -> 51
                "WS", "WSC", "WSWAN", "WSWANC" -> 53
                "NEOGEOCD", "NEOCD" -> 56
                "3DS", "N3DS" -> 62
                "PCECD", "PCENGINECD" -> 76
                else -> 0
            }
        }
        return 0
    }

    @JvmStatic
    @Keep
    fun performNativeServerRequest(
        requestId: Long,
        url: String,
        postData: String?,
        contentType: String?
    ) {
        val bridge = nativeBridge
        if (bridge == null) {
            return
        }
        ioScope.launch {
            var statusCode = 0
            var bodyBytes = ByteArray(0)
            try {
                val builder = Request.Builder()
                    .url(url)
                    .header("User-Agent", RA_USER_AGENT)
                if (!postData.isNullOrEmpty()) {
                    val mediaType = (contentType?.takeIf { it.isNotBlank() }
                        ?: "application/x-www-form-urlencoded").toMediaTypeOrNull()
                    builder.post(postData.toRequestBody(mediaType))
                } else {
                    builder.get()
                }
                httpClient.newCall(builder.build()).execute().use { response ->
                    statusCode = response.code
                    bodyBytes = response.body?.bytes() ?: ByteArray(0)
                }
            } catch (_: Exception) {
                statusCode = 0
                bodyBytes = ByteArray(0)
            }
            try {
                bridge.nativeRaOnHttpResponse(requestId, statusCode, bodyBytes)
            } catch (_: Throwable) {
            }
        }
    }

    @JvmStatic
    @Keep
    fun onNativeRaEvent(
        eventType: Int,
        intArg1: Int,
        intArg2: Int,
        intArg3: Int,
        title: String?,
        detail: String?
    ) {
        val event = when (eventType) {
            1 -> RaEvent.AchievementTriggered(
                title = title.orEmpty(),
                description = detail.orEmpty(),
                points = intArg1,
                isHardcore = intArg2 != 0
            )
            2 -> RaEvent.GameLoaded(
                gameId = intArg1,
                title = title.orEmpty(),
                unlockedCount = intArg2,
                totalCount = intArg3,
                hash = detail.orEmpty()
            )
            3 -> RaEvent.GameCompleted(
                title = title.orEmpty(),
                isHardcore = intArg1 != 0
            )
            4 -> RaEvent.ResetRequired(
                message = detail?.takeIf { it.isNotBlank() }
                    ?: "Modo Hardcore activado: reinicia el juego para validar logros."
            )
            5 -> RaEvent.ServerError(
                message = detail?.takeIf { it.isNotBlank() }
                    ?: "Error de comunicación con RetroAchievements."
            )
            6 -> RaEvent.GameLoadFailed(
                errorCode = intArg1,
                hash = title.orEmpty(),
                message = detail.orEmpty()
            )
            7 -> RaEvent.EmulatorWarning(
                warningId = intArg1,
                title = title.orEmpty(),
                message = detail.orEmpty(),
                isHardcore = intArg2 != 0
            )
            else -> null
        } ?: return
        _events.tryEmit(event)
    }

    fun parseGameAchievementsJson(rawJson: String?): List<RaGameAchievementItem> {
        if (rawJson.isNullOrBlank() || rawJson == "[]") return emptyList()
        return try {
            val arr = org.json.JSONArray(rawJson)
            val list = ArrayList<RaGameAchievementItem>(arr.length())
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                list.add(
                    RaGameAchievementItem(
                        id = obj.optInt("id", 0),
                        title = obj.optString("title", "Logro"),
                        description = obj.optString("description", ""),
                        points = obj.optInt("points", 0),
                        unlocked = obj.optBoolean("unlocked", false),
                        unlockedHardcore = obj.optBoolean("unlockedHardcore", false),
                        unlockEpochSec = obj.optLong("unlockTime", 0L),
                        measuredProgress = obj.optString("measuredProgress", ""),
                        measuredPercent = obj.optDouble("measuredPercent", 0.0).toFloat(),
                        bucketLabel = obj.optString("bucketLabel", "")
                    )
                )
            }
            list
        } catch (_: Exception) {
            emptyList()
        }
    }

    suspend fun resolveHashGameId(hash: String): Result<Int> = withContext(Dispatchers.IO) {
        val cleanHash = hash.trim().lowercase()
        if (cleanHash.isEmpty()) {
            return@withContext Result.failure(IllegalArgumentException("Hash vacío"))
        }
        try {
            val formBody = FormBody.Builder()
                .add("r", "gameid")
                .add("m", cleanHash)
                .build()
            val request = Request.Builder()
                .url(RA_API_URL)
                .header("User-Agent", RA_USER_AGENT)
                .post(formBody)
                .build()

            httpClient.newCall(request).execute().use { response ->
                val rawBody = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    return@withContext Result.failure(IllegalStateException("Error HTTP ${response.code}"))
                }
                val json = JSONObject(rawBody)
                val ok = json.optBoolean("Success", false)
                if (!ok) {
                    val err = json.optString("Error").ifBlank { "Error al consultar RetroAchievements" }
                    return@withContext Result.failure(IllegalStateException(err))
                }
                Result.success(json.optInt("GameID", 0))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private suspend fun fetchUserUnlockIds(
        username: String,
        token: String,
        gameId: Int,
        hardcore: Boolean
    ): Set<Int> = withContext(Dispatchers.IO) {
        try {
            val formBody = FormBody.Builder()
                .add("r", "unlocks")
                .add("u", username)
                .add("t", token)
                .add("g", gameId.toString())
                .add("h", if (hardcore) "1" else "0")
                .build()
            val request = Request.Builder()
                .url(RA_API_URL)
                .header("User-Agent", RA_USER_AGENT)
                .post(formBody)
                .build()

            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@withContext emptySet()
                val rawBody = response.body?.string().orEmpty()
                val json = JSONObject(rawBody)
                if (!json.optBoolean("Success", false)) return@withContext emptySet()
                val arr = json.optJSONArray("UserUnlocks") ?: return@withContext emptySet()
                val ids = HashSet<Int>(arr.length())
                for (i in 0 until arr.length()) {
                    val id = arr.optInt(i, 0)
                    if (id > 0) ids.add(id)
                }
                ids
            }
        } catch (_: Exception) {
            emptySet()
        }
    }

    data class RaGamePatchData(
        val gameId: Int,
        val title: String,
        val achievements: List<RaGameAchievementItem>
    )

    suspend fun fetchGamePatchWithUnlocks(
        username: String,
        token: String,
        gameId: Int
    ): Result<RaGamePatchData> = withContext(Dispatchers.IO) {
        val cleanUser = username.trim()
        if (cleanUser.isEmpty() || token.isBlank() || gameId <= 0) {
            return@withContext Result.failure(IllegalStateException("Sesión no iniciada"))
        }
        try {
            val formBody = FormBody.Builder()
                .add("r", "patch")
                .add("u", cleanUser)
                .add("t", token)
                .add("g", gameId.toString())
                .build()
            val request = Request.Builder()
                .url(RA_API_URL)
                .header("User-Agent", RA_USER_AGENT)
                .post(formBody)
                .build()

            val patchJson = httpClient.newCall(request).execute().use { response ->
                val rawBody = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    return@withContext Result.failure(IllegalStateException("Error HTTP ${response.code}"))
                }
                val json = JSONObject(rawBody)
                if (!json.optBoolean("Success", false)) {
                    val err = json.optString("Error").ifBlank { "No se pudieron obtener los logros del juego." }
                    return@withContext Result.failure(IllegalStateException(err))
                }
                json
            }

            val hardcoreIds = fetchUserUnlockIds(cleanUser, token, gameId, hardcore = true)
            val allUnlockedIds = fetchUserUnlockIds(cleanUser, token, gameId, hardcore = false)

            val patchData = patchJson.optJSONObject("PatchData")
                ?: return@withContext Result.failure(IllegalStateException("Respuesta sin PatchData"))
            val title = patchData.optString("Title", "")
            val achArr = patchData.optJSONArray("Achievements")

            val parsed = mutableListOf<RaGameAchievementItem>()
            if (achArr != null) {
                for (i in 0 until achArr.length()) {
                    val obj = achArr.optJSONObject(i) ?: continue
                    val flags = obj.optInt("Flags", 3)
                    // 3 = RC_ACHIEVEMENT_CATEGORY_CORE
                    if (flags != 3) continue
                    val id = obj.optInt("ID", 0)
                    if (id >= 101000001) continue
                    val isHardcore = id in hardcoreIds
                    val isUnlocked = isHardcore || (id in allUnlockedIds)
                    parsed.add(
                        RaGameAchievementItem(
                            id = id,
                            title = obj.optString("Title", "Logro"),
                            description = obj.optString("Description", ""),
                            points = obj.optInt("Points", 0),
                            unlocked = isUnlocked,
                            unlockedHardcore = isHardcore
                        )
                    )
                }
            }

            // Show unlocked first, then locked, matching in-game grouping
            val ordered = parsed.sortedByDescending { it.unlocked }
            Result.success(
                RaGamePatchData(
                    gameId = patchData.optInt("ID", gameId),
                    title = title,
                    achievements = ordered
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
