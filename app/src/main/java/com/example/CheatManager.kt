package com.example

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject

data class CheatItem(
    val id: String = java.util.UUID.randomUUID().toString(),
    val name: String,
    val code: String,
    val isEnabled: Boolean = true,
    val type: CheatType = CheatType.GAMESHARK
)

enum class CheatType(val label: String) {
    GAMESHARK("GameShark"),
    GAME_GENIE("Game Genie")
}

data class CheatPreset(
    val gamePattern: String,
    val name: String,
    val code: String,
    val type: CheatType,
    val system: String = "ALL"
)

object CheatManager {

    private const val PREF_NAME = "gb_cheats_store"

    // Useful built-in presets for popular GB, GBC, SNES and Sega games
    val POPULAR_PRESETS = listOf(
        // Game Boy & GBC
        CheatPreset("pokemon", "Vidas / PS Infinitos", "01FF16D0", CheatType.GAMESHARK, "GB/GBC"),
        CheatPreset("pokemon", "Dinero Máximo ($999,999)", "019946D3", CheatType.GAMESHARK, "GB/GBC"),
        CheatPreset("pokemon", "Caramelos Raros Infinitos (Slot 1)", "01281ED3", CheatType.GAMESHARK, "GB/GBC"),
        CheatPreset("pokemon", "Master Balls Infinitas (Slot 1)", "01011ED3", CheatType.GAMESHARK, "GB/GBC"),
        CheatPreset("mario", "Vidas Infinitas (99)", "019914DA", CheatType.GAMESHARK, "GB"),
        CheatPreset("mario", "Invencibilidad / Estrella Eterna", "010137DA", CheatType.GAMESHARK, "GB"),
        CheatPreset("tetris", "Puntuación Máxima", "019992C0", CheatType.GAMESHARK, "GB"),
        CheatPreset("tetris", "Líneas Limpias 99", "019998C0", CheatType.GAMESHARK, "GB"),
        CheatPreset("zelda", "Corazones Infinitos", "01405BDB", CheatType.GAMESHARK, "GB/GBC"),
        CheatPreset("zelda", "Rupias Máximas (999)", "01035DDB", CheatType.GAMESHARK, "GB/GBC"),
        CheatPreset("kirby", "Vidas Infinitas", "010629D3", CheatType.GAMESHARK, "GB"),
        CheatPreset("kirby", "Salud / Energía Infinita", "01062AD3", CheatType.GAMESHARK, "GB"),
        CheatPreset("metroid", "Energía Infinita (99)", "019934D0", CheatType.GAMESHARK, "GB"),
        CheatPreset("metroid", "Misiles Máximos", "019936D0", CheatType.GAMESHARK, "GB"),

        // Super Nintendo (SNES Pro Action Replay / Game Genie)
        CheatPreset("world", "Super Mario World - 99 Vidas", "7E0DBE:63", CheatType.GAMESHARK, "SNES"),
        CheatPreset("world", "Super Mario World - Capa & Invencible", "7E0019:02", CheatType.GAMESHARK, "SNES"),
        CheatPreset("alttp", "Zelda ALTTP - Magia & Salud Infinita", "7EF36D:A0", CheatType.GAMESHARK, "SNES"),
        CheatPreset("chrono", "Chrono Trigger - Oro Máximo", "7E02C4:FF", CheatType.GAMESHARK, "SNES"),
        CheatPreset("donkey", "DK Country - Vidas Infinitas", "7E0575:63", CheatType.GAMESHARK, "SNES"),

        // Sega Genesis / Mega Drive (Action Replay / Pro Action Replay)
        CheatPreset("sonic", "Sonic The Hedgehog - Vidas Infinitas", "FFFE12:0009", CheatType.GAMESHARK, "GENESIS"),
        CheatPreset("sonic", "Sonic The Hedgehog - 99 Anillos", "FFFE20:0063", CheatType.GAMESHARK, "GENESIS"),
        CheatPreset("streets", "Streets of Rage 2 - Vidas Infinitas", "FFEF2A:0009", CheatType.GAMESHARK, "GENESIS"),
        CheatPreset("golden", "Golden Axe - Magia Infinita", "FFDF3A:0006", CheatType.GAMESHARK, "GENESIS"),

        // Sega Master System & Game Gear
        CheatPreset("alex", "Alex Kidd - Vidas Infinitas", "00C025:09", CheatType.GAMESHARK, "SMS"),
        CheatPreset("gear", "Sonic Game Gear - Vidas Infinitas", "00D2A6:09", CheatType.GAMESHARK, "GG")
    )

    private fun getPrefs(context: Context): SharedPreferences {
        return context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
    }

    fun loadCheatsForGame(context: Context, romFileName: String, romTitle: String): List<CheatItem> {
        val prefs = getPrefs(context)
        val key = "cheats_${romFileName.lowercase()}"
        val jsonStr = prefs.getString(key, null)

        val list = mutableListOf<CheatItem>()
        if (!jsonStr.isNullOrBlank()) {
            try {
                val array = JSONArray(jsonStr)
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    list.add(
                        CheatItem(
                            id = obj.optString("id", java.util.UUID.randomUUID().toString()),
                            name = obj.optString("name", "Truco #$i"),
                            code = obj.optString("code", ""),
                            isEnabled = obj.optBoolean("isEnabled", true),
                            type = if (obj.optString("type") == "GAME_GENIE") CheatType.GAME_GENIE else CheatType.GAMESHARK
                        )
                    )
                }
            } catch (e: Exception) {
                TelemetryLogger.logError("CHEAT", "Error reading saved cheats for $romFileName", e)
            }
        }

        // If empty, look for matching popular presets and suggest them disabled by default
        if (list.isEmpty()) {
            val lower = "${romFileName.lowercase()} ${romTitle.lowercase()}"
            val matches = POPULAR_PRESETS.filter { lower.contains(it.gamePattern) }
            matches.forEach { preset ->
                list.add(
                    CheatItem(
                        name = preset.name,
                        code = preset.code,
                        isEnabled = false,
                        type = preset.type
                    )
                )
            }
            if (list.isNotEmpty()) {
                saveCheatsForGame(context, romFileName, list)
            }
        }

        return list
    }

    fun saveCheatsForGame(context: Context, romFileName: String, cheats: List<CheatItem>) {
        val prefs = getPrefs(context)
        val key = "cheats_${romFileName.lowercase()}"
        val array = JSONArray()
        for (c in cheats) {
            val obj = JSONObject().apply {
                put("id", c.id)
                put("name", c.name)
                put("code", c.code.trim())
                put("isEnabled", c.isEnabled)
                put("type", c.type.name)
            }
            array.put(obj)
        }
        prefs.edit().putString(key, array.toString()).apply()
    }

    /**
     * Applies all enabled cheats to the Libretro core.
     */
    fun applyCheats(nativeLibretro: NativeLibretro, cheats: List<CheatItem>) {
        nativeLibretro.nativeCheatReset()
        var index = 0
        for (cheat in cheats) {
            if (cheat.isEnabled && cheat.code.isNotBlank()) {
                val cleanCode = cheat.code.trim().replace(" ", "")
                val ok = nativeLibretro.nativeCheatSet(index, true, cleanCode)
                if (ok) {
                    TelemetryLogger.log("CHEAT", "Applied cheat: ${cheat.name} ($cleanCode)")
                }
                index++
            }
        }
    }
}
