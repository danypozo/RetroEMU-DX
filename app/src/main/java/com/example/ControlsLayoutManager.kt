package com.example

import org.json.JSONObject

/**
 * Representa los desplazamientos en píxeles (X, Y) asignados por el usuario
 * a cada grupo de controles táctiles en pantalla.
 */
data class ControlGroupOffsets(
    val dpadX: Float = 0f,
    val dpadY: Float = 0f,
    val actionX: Float = 0f,
    val actionY: Float = 0f,
    val cStickX: Float = 0f,
    val cStickY: Float = 0f,
    val shouldersX: Float = 0f,
    val shouldersY: Float = 0f,
    val startSelectX: Float = 0f,
    val startSelectY: Float = 0f,
    val quickBarX: Float = 0f,
    val quickBarY: Float = 0f,
    val buttonOffsets: Map<String, Pair<Float, Float>> = emptyMap()
) {
    fun getButtonOffsetX(id: String): Float =
        buttonOffsets[id]?.first ?: if (id == "gc_c_stick") cStickX else 0f

    fun getButtonOffsetY(id: String): Float =
        buttonOffsets[id]?.second ?: if (id == "gc_c_stick") cStickY else 0f

    fun withButtonDelta(id: String, dx: Float, dy: Float): ControlGroupOffsets {
        val current = buttonOffsets[id] ?: if (id == "gc_c_stick") (cStickX to cStickY) else (0f to 0f)
        val updated = buttonOffsets.toMutableMap()
        updated[id] = (current.first + dx) to (current.second + dy)
        return copy(buttonOffsets = updated)
    }

    fun withButtonOffset(id: String, x: Float, y: Float): ControlGroupOffsets {
        val updated = buttonOffsets.toMutableMap()
        updated[id] = x to y
        return copy(buttonOffsets = updated)
    }

    fun withMultipleButtonOffsets(updates: Map<String, Pair<Float, Float>>): ControlGroupOffsets {
        if (updates.isEmpty()) return this
        val updated = buttonOffsets.toMutableMap()
        updates.forEach { (id, pos) -> updated[id] = pos }
        return copy(buttonOffsets = updated)
    }

    fun hasCustomOffsetForAny(vararg ids: String): Boolean {
        return ids.any { id ->
            val pair = buttonOffsets[id]
            pair != null && (kotlin.math.abs(pair.first) > 0.5f || kotlin.math.abs(pair.second) > 0.5f)
        }
    }

    fun toJson(): JSONObject {
        return JSONObject().apply {
            put("dpadX", dpadX.toDouble())
            put("dpadY", dpadY.toDouble())
            put("actionX", actionX.toDouble())
            put("actionY", actionY.toDouble())
            put("cStickX", cStickX.toDouble())
            put("cStickY", cStickY.toDouble())
            put("shouldersX", shouldersX.toDouble())
            put("shouldersY", shouldersY.toDouble())
            put("startSelectX", startSelectX.toDouble())
            put("startSelectY", startSelectY.toDouble())
            put("quickBarX", quickBarX.toDouble())
            put("quickBarY", quickBarY.toDouble())
            if (buttonOffsets.isNotEmpty()) {
                val btnsJson = JSONObject()
                buttonOffsets.forEach { (key, pair) ->
                    val item = JSONObject().apply {
                        put("x", pair.first.toDouble())
                        put("y", pair.second.toDouble())
                    }
                    btnsJson.put(key, item)
                }
                put("buttons", btnsJson)
            }
        }
    }

    companion object {
        fun fromJson(obj: JSONObject): ControlGroupOffsets {
            val parsedButtons = mutableMapOf<String, Pair<Float, Float>>()
            val btnsObj = obj.optJSONObject("buttons")
            if (btnsObj != null) {
                val keys = btnsObj.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    val item = btnsObj.optJSONObject(k)
                    if (item != null) {
                        val bx = item.optDouble("x", 0.0).toFloat()
                        val by = item.optDouble("y", 0.0).toFloat()
                        parsedButtons[k] = bx to by
                    }
                }
            }
            return ControlGroupOffsets(
                dpadX = obj.optDouble("dpadX", 0.0).toFloat(),
                dpadY = obj.optDouble("dpadY", 0.0).toFloat(),
                actionX = obj.optDouble("actionX", 0.0).toFloat(),
                actionY = obj.optDouble("actionY", 0.0).toFloat(),
                cStickX = obj.optDouble("cStickX", 0.0).toFloat(),
                cStickY = obj.optDouble("cStickY", 0.0).toFloat(),
                shouldersX = obj.optDouble("shouldersX", 0.0).toFloat(),
                shouldersY = obj.optDouble("shouldersY", 0.0).toFloat(),
                startSelectX = obj.optDouble("startSelectX", 0.0).toFloat(),
                startSelectY = obj.optDouble("startSelectY", 0.0).toFloat(),
                quickBarX = obj.optDouble("quickBarX", 0.0).toFloat(),
                quickBarY = obj.optDouble("quickBarY", 0.0).toFloat(),
                buttonOffsets = parsedButtons
            )
        }
    }
}

/**
 * Familias o agrupaciones de sistemas según la disposición física y visual de sus controles en pantalla.
 * Permite que modificar el diseño o posición en un sistema (como GameCube) sincronice automáticamente
 * a todos los miembros de esa familia (como Sega Triforce y GameCube HD).
 */
enum class ControlStyleGroup(val id: String, val displayName: String, val badge: String) {
    GAMECUBE("STYLE_GAMECUBE", "GameCube & Sega Triforce", "🟣"),
    SEGA_6BTN("STYLE_SEGA_6BTN", "Sega 6 Botones & Arcade", "🌀"),
    NEOGEO("STYLE_NEOGEO", "Neo Geo Arcade (4 Botones)", "💿"),
    DIAMOND_4BTN("STYLE_DIAMOND_4BTN", "Diamond 4 Botones (SNES / PSX / DC / NDS / 3DS)", "🎮"),
    PSP("STYLE_PSP", "Sony PSP (Stick + Cruceta + △○✕□)", "🛸"),
    N64("STYLE_N64", "Nintendo 64", "🪐"),
    WII("STYLE_WII", "Nintendo Wii", "🕹️"),
    CLASSIC_2BTN("STYLE_CLASSIC_2BTN", "Clásico 2 Botones (GBA / NES / Game Boy / PCE)", "🔴")
}

object ControlsLayoutManager {

    fun getControlStyleGroup(systemTag: String?): ControlStyleGroup {
        val clean = KeyMappingManager.cleanSystemTag(systemTag)
        return when (clean) {
            "GC", "TRIFORCE", "GCHD" -> ControlStyleGroup.GAMECUBE
            "GENESIS", "MD", "MEGADRIVE_MSU", "MD_MSU", "32X", "SEGACD", "SATURN", "CPS1", "CPS2", "CPS3", "NAOMI", "NAOMI2", "ATOMISWAVE" -> ControlStyleGroup.SEGA_6BTN
            "NEOGEO", "NEOGEOCD" -> ControlStyleGroup.NEOGEO
            "PSP" -> ControlStyleGroup.PSP
            "SNES", "MSU1", "SATELLAVIEW", "SUFAMI", "PSX", "DREAMCAST", "NDS", "3DS" -> ControlStyleGroup.DIAMOND_4BTN
            "N64" -> ControlStyleGroup.N64
            "WII" -> ControlStyleGroup.WII
            else -> ControlStyleGroup.CLASSIC_2BTN
        }
    }

    fun getSystemsInStyleGroup(group: ControlStyleGroup): List<String> {
        return when (group) {
            ControlStyleGroup.GAMECUBE -> listOf("GC", "TRIFORCE", "GCHD")
            ControlStyleGroup.SEGA_6BTN -> listOf("GENESIS", "MD", "MEGADRIVE_MSU", "MD_MSU", "32X", "SEGACD", "SATURN", "CPS1", "CPS2", "CPS3", "NAOMI", "NAOMI2", "ATOMISWAVE")
            ControlStyleGroup.NEOGEO -> listOf("NEOGEO", "NEOGEOCD")
            ControlStyleGroup.PSP -> listOf("PSP")
            ControlStyleGroup.DIAMOND_4BTN -> listOf("SNES", "MSU1", "SATELLAVIEW", "SUFAMI", "PSX", "DREAMCAST", "NDS", "3DS")
            ControlStyleGroup.N64 -> listOf("N64")
            ControlStyleGroup.WII -> listOf("WII")
            ControlStyleGroup.CLASSIC_2BTN -> listOf("GBA", "NES", "GB", "GBC", "SMS", "SG1000", "GG", "PCE", "PCECD", "SGX", "NGP", "NGPC", "WS", "WSC", "ATARI2600", "ATARI5200", "ATARI7800", "LYNX")
        }
    }

    private fun sanitizeOffsetsForSystem(cleanTag: String, offsets: ControlGroupOffsets): ControlGroupOffsets {
        if (cleanTag == "GBA") {
            val hasDiamondKeys = offsets.buttonOffsets.keys.any {
                it == "btn_action_a" || it == "btn_action_b" || it == "btn_action_x" || it == "btn_action_y"
            }
            val hasGbaKeys = offsets.buttonOffsets.keys.any {
                it == "btn_gba_a" || it == "btn_gba_b"
            }
            if (hasDiamondKeys && !hasGbaKeys) {
                val cleanedButtons = offsets.buttonOffsets.filterKeys {
                    it != "btn_action_a" && it != "btn_action_b" && it != "btn_action_x" && it != "btn_action_y"
                }
                return offsets.copy(
                    actionX = 0f,
                    actionY = 0f,
                    buttonOffsets = cleanedButtons
                )
            }
        }
        return offsets
    }

    fun getOffsets(json: String?, systemTag: String, isLandscape: Boolean): ControlGroupOffsets {
        if (json.isNullOrBlank()) return ControlGroupOffsets()
        try {
            val root = JSONObject(json)
            val cleanTag = KeyMappingManager.cleanSystemTag(systemTag)
            val orient = if (isLandscape) "landscape" else "portrait"
            val directKey = "${cleanTag}_$orient"
            val group = getControlStyleGroup(systemTag)
            val groupKey = "${group.id}_$orient"

            if (cleanTag == "PSP") {
                // Only load PSP offsets if explicitly saved under STYLE_PSP (ignoring any legacy DIAMOND_4BTN propagation)
                if (root.has(groupKey)) {
                    return sanitizeOffsetsForSystem(cleanTag, ControlGroupOffsets.fromJson(root.getJSONObject(groupKey)))
                }
                return ControlGroupOffsets()
            }

            // 1. Direct system key (e.g. GC_landscape)
            if (root.has(directKey)) {
                return sanitizeOffsetsForSystem(cleanTag, ControlGroupOffsets.fromJson(root.getJSONObject(directKey)))
            }

            // 2. Family Style group key (e.g. STYLE_GAMECUBE_landscape)
            if (root.has(groupKey)) {
                return sanitizeOffsetsForSystem(cleanTag, ControlGroupOffsets.fromJson(root.getJSONObject(groupKey)))
            }

            // 3. Check any sibling in the same controller style family
            val siblings = getSystemsInStyleGroup(group)
            for (sib in siblings) {
                val sibClean = KeyMappingManager.cleanSystemTag(sib)
                val sibKey = "${sibClean}_$orient"
                if (root.has(sibKey)) {
                    return sanitizeOffsetsForSystem(cleanTag, ControlGroupOffsets.fromJson(root.getJSONObject(sibKey)))
                }
            }

            // 4. Intento por sistema general (sin orientación)
            if (root.has(cleanTag)) {
                return sanitizeOffsetsForSystem(cleanTag, ControlGroupOffsets.fromJson(root.getJSONObject(cleanTag)))
            }
            if (root.has(group.id)) {
                return sanitizeOffsetsForSystem(cleanTag, ControlGroupOffsets.fromJson(root.getJSONObject(group.id)))
            }

            // 5. Fallback por orientación general
            val orientKey = "ALL_$orient"
            if (root.has(orientKey)) {
                return sanitizeOffsetsForSystem(cleanTag, ControlGroupOffsets.fromJson(root.getJSONObject(orientKey)))
            }
        } catch (_: Exception) {}
        return ControlGroupOffsets()
    }

    fun saveOffsets(
        currentJson: String?,
        systemTag: String,
        isLandscape: Boolean,
        offsets: ControlGroupOffsets,
        syncGroup: Boolean = true
    ): String {
        val root = try {
            if (!currentJson.isNullOrBlank()) JSONObject(currentJson) else JSONObject()
        } catch (_: Exception) {
            JSONObject()
        }
        val cleanTag = KeyMappingManager.cleanSystemTag(systemTag)
        val orient = if (isLandscape) "landscape" else "portrait"
        val directKey = "${cleanTag}_$orient"
        val offsetsJson = offsets.toJson()

        // 1. Guardar para este sistema específico
        root.put(directKey, offsetsJson)

        // 2. Guardar para la clave general del grupo de estilo
        val group = getControlStyleGroup(systemTag)
        val groupKey = "${group.id}_$orient"
        root.put(groupKey, offsetsJson)

        // 3. Propagar a todos los sistemas hermanos de la misma familia de controles
        if (syncGroup) {
            val siblings = getSystemsInStyleGroup(group)
            for (sib in siblings) {
                val sibClean = KeyMappingManager.cleanSystemTag(sib)
                val sibKey = "${sibClean}_$orient"
                root.put(sibKey, offsetsJson)
            }
        }

        return root.toString()
    }

    fun resetOffsets(
        currentJson: String?,
        systemTag: String,
        isLandscape: Boolean,
        syncGroup: Boolean = true
    ): String {
        val root = try {
            if (!currentJson.isNullOrBlank()) JSONObject(currentJson) else JSONObject()
        } catch (_: Exception) {
            JSONObject()
        }
        val cleanTag = KeyMappingManager.cleanSystemTag(systemTag)
        val orient = if (isLandscape) "landscape" else "portrait"
        val directKey = "${cleanTag}_$orient"
        root.remove(directKey)

        val group = getControlStyleGroup(systemTag)
        val groupKey = "${group.id}_$orient"
        root.remove(groupKey)

        if (syncGroup) {
            val siblings = getSystemsInStyleGroup(group)
            for (sib in siblings) {
                val sibClean = KeyMappingManager.cleanSystemTag(sib)
                val sibKey = "${sibClean}_$orient"
                root.remove(sibKey)
            }
        }

        return root.toString()
    }
}
