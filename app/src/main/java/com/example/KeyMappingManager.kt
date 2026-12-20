package com.example

import android.content.Context
import android.hardware.input.InputManager
import android.os.Build
import android.view.InputDevice
import android.view.KeyEvent
import android.view.MotionEvent
import org.json.JSONObject

data class DetectedInputDeviceInfo(
    val id: Int,
    val name: String,
    val isGamepadSource: Boolean,
    val isJoystickSource: Boolean,
    val isExternal: Boolean,
    val supportedGamepadButtons: Int,
    val isRecognizedAsGamepad: Boolean,
    val isUserIgnored: Boolean,
    val rejectReason: String?
)

enum class LibraryNavAction {
    NAV_UP,
    NAV_DOWN,
    NAV_LEFT,
    NAV_RIGHT,
    NAV_CONFIRM_A,
    NAV_BACK_B,
    NAV_FAVORITE_X,
    NAV_SEARCH_Y,
    NAV_PAGE_PREV_L,
    NAV_PAGE_NEXT_R
}

object KeyMappingManager {

    private var physicalMask = 0
    private var menuButtonKeyCode = 0
    var pendingCaptureListener: ((Int) -> Unit)? = null
    private var lastMotionActionTime = 0L
    private var lastStickHorizontal = 0
    private var lastStickVertical = 0

    // Customizable mappings: Action ID to Primary KeyCode
    private val keyMap = mutableMapOf<Int, Int>(
        NativeLibretro.BTN_A to KeyEvent.KEYCODE_BUTTON_A,
        NativeLibretro.BTN_B to KeyEvent.KEYCODE_BUTTON_B,
        NativeLibretro.BTN_START to KeyEvent.KEYCODE_BUTTON_START,
        NativeLibretro.BTN_SELECT to KeyEvent.KEYCODE_BUTTON_SELECT,
        NativeLibretro.BTN_UP to KeyEvent.KEYCODE_DPAD_UP,
        NativeLibretro.BTN_DOWN to KeyEvent.KEYCODE_DPAD_DOWN,
        NativeLibretro.BTN_LEFT to KeyEvent.KEYCODE_DPAD_LEFT,
        NativeLibretro.BTN_RIGHT to KeyEvent.KEYCODE_DPAD_RIGHT,
        NativeLibretro.BTN_L to KeyEvent.KEYCODE_BUTTON_L1,
        NativeLibretro.BTN_R to KeyEvent.KEYCODE_BUTTON_R1,
        NativeLibretro.BTN_L2 to KeyEvent.KEYCODE_BUTTON_L2,
        NativeLibretro.BTN_R2 to KeyEvent.KEYCODE_BUTTON_R2,
        NativeLibretro.BTN_X to KeyEvent.KEYCODE_BUTTON_X,
        NativeLibretro.BTN_Y to KeyEvent.KEYCODE_BUTTON_Y,
        NativeLibretro.BTN_L3 to KeyEvent.KEYCODE_BUTTON_THUMBL,
        NativeLibretro.BTN_R3 to KeyEvent.KEYCODE_BUTTON_THUMBR,
        NativeLibretro.BTN_TURBO to 0,
        NativeLibretro.BTN_REWIND to 0
    )

    // Keyboard Fallback mappings
    private val keyboardFallbackMap = mapOf(
        KeyEvent.KEYCODE_X to NativeLibretro.BTN_A,
        KeyEvent.KEYCODE_K to NativeLibretro.BTN_A,
        KeyEvent.KEYCODE_SPACE to NativeLibretro.BTN_A,
        KeyEvent.KEYCODE_Z to NativeLibretro.BTN_B,
        KeyEvent.KEYCODE_J to NativeLibretro.BTN_B,
        KeyEvent.KEYCODE_ENTER to NativeLibretro.BTN_START,
        KeyEvent.KEYCODE_NUMPAD_ENTER to NativeLibretro.BTN_START,
        KeyEvent.KEYCODE_SHIFT_RIGHT to NativeLibretro.BTN_SELECT,
        KeyEvent.KEYCODE_SHIFT_LEFT to NativeLibretro.BTN_SELECT,
        KeyEvent.KEYCODE_TAB to NativeLibretro.BTN_TURBO,
        KeyEvent.KEYCODE_W to NativeLibretro.BTN_UP,
        KeyEvent.KEYCODE_S to NativeLibretro.BTN_DOWN,
        KeyEvent.KEYCODE_A to NativeLibretro.BTN_LEFT,
        KeyEvent.KEYCODE_D to NativeLibretro.BTN_RIGHT,
        KeyEvent.KEYCODE_Q to NativeLibretro.BTN_L,
        KeyEvent.KEYCODE_E to NativeLibretro.BTN_R,
        KeyEvent.KEYCODE_F to NativeLibretro.BTN_TURBO,
        KeyEvent.KEYCODE_R to NativeLibretro.BTN_REWIND,
        KeyEvent.KEYCODE_GRAVE to NativeLibretro.BTN_REWIND
    )

    fun setMenuButtonKeyCode(keyCode: Int) {
        menuButtonKeyCode = keyCode
        TelemetryLogger.log("INPUT", "Menu button mapped to keyCode=$keyCode (${getKeyName(keyCode)})")
    }

    fun isCapturing(): Boolean = pendingCaptureListener != null

    fun getMenuButtonKeyCode(): Int = menuButtonKeyCode

    fun startCapture(onCaptured: (Int) -> Unit) {
        physicalMask = 0
        pendingCaptureListener = onCaptured
        TelemetryLogger.log("INPUT", "Started capturing next physical button/key press...")
    }

    fun stopCapture() {
        if (pendingCaptureListener != null) {
            pendingCaptureListener = null
            physicalMask = 0
            TelemetryLogger.log("INPUT", "Key capture stopped.")
        }
    }

    fun captureKey(keyCode: Int): Boolean {
        // Ignore volume controls to allow system volume change without remapping
        if (keyCode == KeyEvent.KEYCODE_VOLUME_UP || keyCode == KeyEvent.KEYCODE_VOLUME_DOWN || keyCode == KeyEvent.KEYCODE_VOLUME_MUTE) {
            return false
        }
        val listener = pendingCaptureListener
        if (listener != null) {
            pendingCaptureListener = null
            physicalMask = 0
            TelemetryLogger.log("INPUT", "Successfully captured button: keyCode=$keyCode (${getKeyName(keyCode)})")
            listener.invoke(keyCode)
            return true
        }
        return false
    }

    var onHotkeyTriggered: ((hotkeyAction: String) -> Unit)? = null
    var detectedControllerProfileName: String = "Estándar Android"
    private var hotkeyButtonKeyCode: Int = KeyEvent.KEYCODE_BUTTON_SELECT
    private var isHotkeyPressed: Boolean = false
    private val activeGameKeyDowns = mutableSetOf<Int>()
    @Volatile
    private var ignoreInputUntilUptimeMs: Long = 0L

    const val HOTKEY_ACTION_SAVE_STATE = "SAVE_STATE"
    const val HOTKEY_ACTION_LOAD_STATE = "LOAD_STATE"
    const val HOTKEY_ACTION_PAUSE_MENU = "PAUSE_MENU"
    const val HOTKEY_ACTION_REWIND = "REWIND"
    const val HOTKEY_ACTION_TURBO = "TURBO"
    const val HOTKEY_ACTION_SLOT_UP = "SLOT_UP"
    const val HOTKEY_ACTION_SLOT_DOWN = "SLOT_DOWN"

    private val defaultHotkeyActionMap = mapOf(
        HOTKEY_ACTION_SAVE_STATE to KeyEvent.KEYCODE_BUTTON_R1,
        HOTKEY_ACTION_LOAD_STATE to KeyEvent.KEYCODE_BUTTON_L1,
        HOTKEY_ACTION_PAUSE_MENU to KeyEvent.KEYCODE_BUTTON_X,
        HOTKEY_ACTION_REWIND to KeyEvent.KEYCODE_BUTTON_Y,
        HOTKEY_ACTION_TURBO to KeyEvent.KEYCODE_BUTTON_B,
        HOTKEY_ACTION_SLOT_UP to KeyEvent.KEYCODE_DPAD_UP,
        HOTKEY_ACTION_SLOT_DOWN to KeyEvent.KEYCODE_DPAD_DOWN
    )

    private val hotkeyActionMap = defaultHotkeyActionMap.toMutableMap()

    fun setHotkeyButtonKeyCode(keyCode: Int) {
        hotkeyButtonKeyCode = keyCode
        isHotkeyPressed = false
        TelemetryLogger.log("HOTKEY", "Botón activador de Hotkey configurado: $keyCode (${getKeyName(keyCode)})")
    }

    fun getHotkeyButtonKeyCode(): Int = hotkeyButtonKeyCode

    fun setHotkeyActionKeyCode(action: String, keyCode: Int) {
        hotkeyActionMap[action] = keyCode
        TelemetryLogger.log("HOTKEY", "Atajo $action asignado a $keyCode (${getKeyName(keyCode)})")
    }

    fun getHotkeyActionKeyCode(action: String): Int =
        hotkeyActionMap[action] ?: defaultHotkeyActionMap[action] ?: 0

    fun getAllHotkeyActions(): Map<String, Int> = hotkeyActionMap.toMap()

    fun resetHotkeyMappingsToDefaults() {
        hotkeyButtonKeyCode = KeyEvent.KEYCODE_BUTTON_SELECT
        hotkeyActionMap.clear()
        hotkeyActionMap.putAll(defaultHotkeyActionMap)
        isHotkeyPressed = false
        TelemetryLogger.log("HOTKEY", "Atajos Hotkey restablecidos a valores por defecto")
    }

    fun hotkeyMappingsToJson(): String {
        val obj = JSONObject()
        for ((action, code) in hotkeyActionMap) {
            obj.put(action, code)
        }
        return obj.toString()
    }

    fun loadHotkeyMappingsFromJson(jsonStr: String?) {
        if (jsonStr.isNullOrBlank()) return
        try {
            val obj = JSONObject(jsonStr)
            val keys = obj.keys()
            while (keys.hasNext()) {
                val action = keys.next()
                hotkeyActionMap[action] = obj.getInt(action)
            }
        } catch (e: Exception) {
            TelemetryLogger.logError("HOTKEY", "Failed to parse hotkey mappings JSON", e)
        }
    }

    fun getSelectableGamepadButtonOptions(): List<Pair<Int, String>> = listOf(
        0 to "Ninguno (Desactivado)",
        KeyEvent.KEYCODE_BUTTON_SELECT to "SELECT",
        KeyEvent.KEYCODE_BUTTON_START to "START",
        KeyEvent.KEYCODE_BUTTON_L1 to "Gatillo L1",
        KeyEvent.KEYCODE_BUTTON_R1 to "Gatillo R1",
        KeyEvent.KEYCODE_BUTTON_L2 to "Gatillo L2",
        KeyEvent.KEYCODE_BUTTON_R2 to "Gatillo R2",
        KeyEvent.KEYCODE_BUTTON_THUMBL to "Stick Izq (L3)",
        KeyEvent.KEYCODE_BUTTON_THUMBR to "Stick Der (R3)",
        KeyEvent.KEYCODE_BUTTON_A to "Botón A",
        KeyEvent.KEYCODE_BUTTON_B to "Botón B",
        KeyEvent.KEYCODE_BUTTON_X to "Botón X",
        KeyEvent.KEYCODE_BUTTON_Y to "Botón Y",
        KeyEvent.KEYCODE_DPAD_UP to "Cruceta Arriba",
        KeyEvent.KEYCODE_DPAD_DOWN to "Cruceta Abajo",
        KeyEvent.KEYCODE_DPAD_LEFT to "Cruceta Izquierda",
        KeyEvent.KEYCODE_DPAD_RIGHT to "Cruceta Derecha",
        KeyEvent.KEYCODE_BUTTON_MODE to "Botón Home / Guía",
        KeyEvent.KEYCODE_BACK to "Botón Atrás / Back"
    )

    fun markGameSessionStarted(graceDurationMs: Long = 380L) {
        reset()
        ignoreInputUntilUptimeMs = android.os.SystemClock.uptimeMillis() + graceDurationMs
    }

    fun autoDetectAndApplyControllerProfile(deviceName: String?): String {
        if (deviceName.isNullOrBlank()) return detectedControllerProfileName
        val lower = deviceName.lowercase()
        val profile = when {
            lower.contains("xbox") || lower.contains("wireless controller") -> {
                keyMap[NativeLibretro.BTN_A] = KeyEvent.KEYCODE_BUTTON_A
                keyMap[NativeLibretro.BTN_B] = KeyEvent.KEYCODE_BUTTON_B
                keyMap[NativeLibretro.BTN_X] = KeyEvent.KEYCODE_BUTTON_X
                keyMap[NativeLibretro.BTN_Y] = KeyEvent.KEYCODE_BUTTON_Y
                "Xbox Wireless Controller"
            }
            lower.contains("dualsense") || lower.contains("dualshock") || lower.contains("playstation") || lower.contains("sony") -> {
                keyMap[NativeLibretro.BTN_A] = KeyEvent.KEYCODE_BUTTON_A
                keyMap[NativeLibretro.BTN_B] = KeyEvent.KEYCODE_BUTTON_B
                keyMap[NativeLibretro.BTN_X] = KeyEvent.KEYCODE_BUTTON_X
                keyMap[NativeLibretro.BTN_Y] = KeyEvent.KEYCODE_BUTTON_Y
                "Sony DualSense / DualShock"
            }
            lower.contains("8bitdo") || lower.contains("sn30") || lower.contains("pro 2") -> {
                keyMap[NativeLibretro.BTN_A] = KeyEvent.KEYCODE_BUTTON_A
                keyMap[NativeLibretro.BTN_B] = KeyEvent.KEYCODE_BUTTON_B
                "8BitDo Gamepad"
            }
            lower.contains("retroid") || lower.contains("odin") || lower.contains("anbernic") || lower.contains("powkiddy") -> {
                keyMap[NativeLibretro.BTN_A] = KeyEvent.KEYCODE_BUTTON_A
                keyMap[NativeLibretro.BTN_B] = KeyEvent.KEYCODE_BUTTON_B
                "Consola Portátil (Retroid/Odin)"
            }
            else -> "Mando Estándar Android"
        }
        detectedControllerProfileName = profile
        TelemetryLogger.log("INPUT", "✓ Perfil de mando detectado y configurado: $profile ($deviceName)")
        return profile
    }

    private val NON_GAMEPAD_NAME_KEYWORDS = listOf(
        // Smartwatches & wearables
        "watch", "galaxy watch", "galaxy fit", "galaxy ring", "gear s", "gear fit",
        "wear os", "wearos", "pixel watch", "garmin", "amazfit", "fitbit",
        "mi band", "miband", "smart band", "smartband", "huawei watch", "honor watch",
        "redmi watch", "xiaomi watch", "oneplus watch", "oppo watch", "apple watch",
        "ticwatch", "suunto", "polar", "whoop", "coros", "zepp", "fossil", "withings",
        "oura", "reloj", "smartwatch", "wearable", "sm-r8", "sm-r9", "sm-l3", "sm-l7",
        // Audio, headsets, remotes
        "avrcp", "headset", "headphone", "earbud", "earphone", "airpods", "galaxy buds",
        "buds", "freebuds", "jabra", "bose", "sony wh-", "sony wf-", "speaker",
        "soundbar", "microphone", "hands-free", "handsfree", "a2dp", "hfp",
        // Sensors, touch, stylus, system keys, mice, remotes
        "fingerprint", "uinput-fpc", "fpc1020", "goodix", "touchscreen", "touch_dev",
        "touchpanel", "sec_touchscreen", "touchpad", "trackpad", "trackball",
        "stylus", "s pen", "s-pen", "wacom", "digitizer", "accelerometer", "gyroscope",
        "magnetometer", "proximity", "rotary", "crown", "bezel", "gpio-keys",
        "qpnp_pon", "pmic", "pwrkey", "lid switch", "hall sensor", "virtual",
        "uinput-folio", "cover keyboard", "book cover", "mouse", "remote control",
        "tv remote", "selfie", "shutter", "presenter", "clicker", "barcode", "scanner"
    )

    private val CORE_GAMEPAD_KEYCODES = intArrayOf(
        KeyEvent.KEYCODE_BUTTON_A,
        KeyEvent.KEYCODE_BUTTON_B,
        KeyEvent.KEYCODE_BUTTON_X,
        KeyEvent.KEYCODE_BUTTON_Y,
        KeyEvent.KEYCODE_BUTTON_L1,
        KeyEvent.KEYCODE_BUTTON_R1,
        KeyEvent.KEYCODE_BUTTON_START,
        KeyEvent.KEYCODE_BUTTON_SELECT,
        KeyEvent.KEYCODE_BUTTON_THUMBL,
        KeyEvent.KEYCODE_BUTTON_THUMBR,
        KeyEvent.KEYCODE_BUTTON_1,
        KeyEvent.KEYCODE_BUTTON_2,
        KeyEvent.KEYCODE_BUTTON_3,
        KeyEvent.KEYCODE_BUTTON_4
    )

    @Volatile
    private var userIgnoredDeviceNamesLower: Set<String> = emptySet()

    fun setUserIgnoredDeviceNames(names: Set<String>) {
        userIgnoredDeviceNamesLower = names
            .map { it.trim().lowercase() }
            .filter { it.isNotEmpty() }
            .toSet()
    }

    fun isDeviceUserIgnored(deviceName: String?): Boolean {
        val norm = deviceName?.trim()?.lowercase().orEmpty()
        return norm.isNotEmpty() && norm in userIgnoredDeviceNamesLower
    }

    /**
     * Validates that an Android InputDevice is an actual physical gamepad/controller
     * (USB, Bluetooth, or built-in handheld controls) and NOT a smartwatch, wearable,
     * audio headset, rotary encoder, sensor, stylus, mouse, virtual device, or user-ignored device.
     */
    fun isRealPhysicalGamepad(device: InputDevice?): Boolean {
        return describeNonGamepadReason(device) == null
    }

    /**
     * Returns null if the device is a valid physical gamepad, or a short reason string if rejected.
     */
    fun describeNonGamepadReason(device: InputDevice?): String? {
        if (device == null) return "null device"
        if (device.id <= 0) return "invalid id=${device.id}"
        if (device.isVirtual) return "virtual device"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1 && !device.isEnabled) {
            return "disabled device"
        }

        if (isDeviceUserIgnored(device.name)) {
            return "ignorado por el usuario"
        }

        val sources = device.sources
        val hasGamepadSource = (sources and InputDevice.SOURCE_GAMEPAD) == InputDevice.SOURCE_GAMEPAD
        val hasJoystickSource = (sources and InputDevice.SOURCE_JOYSTICK) == InputDevice.SOURCE_JOYSTICK
        if (!hasGamepadSource && !hasJoystickSource) {
            return "no gamepad/joystick source"
        }

        // Reject rotary encoders (smartwatch bezels/crowns), touchscreens, and styluses
        if ((sources and InputDevice.SOURCE_ROTARY_ENCODER) == InputDevice.SOURCE_ROTARY_ENCODER) {
            return "rotary encoder source"
        }
        if ((sources and InputDevice.SOURCE_TOUCHSCREEN) == InputDevice.SOURCE_TOUCHSCREEN) {
            return "touchscreen source"
        }
        if ((sources and InputDevice.SOURCE_STYLUS) == InputDevice.SOURCE_STYLUS) {
            return "stylus source"
        }

        val normalizedName = device.name?.trim()?.lowercase().orEmpty()
        val matchedBlockedKeyword = NON_GAMEPAD_NAME_KEYWORDS.firstOrNull { keyword ->
            normalizedName.contains(keyword)
        }
        if (matchedBlockedKeyword != null) {
            return "blocked keyword '$matchedBlockedKeyword'"
        }

        // Require actual gamepad hardware buttons (smartwatches, accelerometers, and AVRCP
        // peripherals that advertise SOURCE_JOYSTICK/SOURCE_GAMEPAD do not expose >= 2 gamepad keys)
        val supportedGamepadButtons = device.hasKeys(*CORE_GAMEPAD_KEYCODES).count { it }
        if (supportedGamepadButtons < 2) {
            return "insufficient gamepad buttons ($supportedGamepadButtons)"
        }

        // If device only advertises SOURCE_JOYSTICK (without SOURCE_GAMEPAD), also require directional input
        if (!hasGamepadSource && hasJoystickSource) {
            val hasStickAxes =
                device.getMotionRange(MotionEvent.AXIS_X, InputDevice.SOURCE_JOYSTICK) != null &&
                device.getMotionRange(MotionEvent.AXIS_Y, InputDevice.SOURCE_JOYSTICK) != null
            val hasHatAxes =
                device.getMotionRange(MotionEvent.AXIS_HAT_X, InputDevice.SOURCE_JOYSTICK) != null &&
                device.getMotionRange(MotionEvent.AXIS_HAT_Y, InputDevice.SOURCE_JOYSTICK) != null
            val hasDpadKeys = device.hasKeys(
                KeyEvent.KEYCODE_DPAD_UP,
                KeyEvent.KEYCODE_DPAD_DOWN,
                KeyEvent.KEYCODE_DPAD_LEFT,
                KeyEvent.KEYCODE_DPAD_RIGHT
            ).count { it } >= 4
            if (!hasStickAxes && !hasHatAxes && !hasDpadKeys) {
                return "joystick without stick/hat/dpad"
            }
        }

        return null
    }

    /**
     * Scans connected Android InputDevices and returns the first verified physical gamepad name,
     * or null if none is connected (respecting both automatic filters and user-ignored devices).
     */
    fun findActivePhysicalGamepad(context: Context): String? {
        val im = context.getSystemService(Context.INPUT_SERVICE) as? InputManager ?: return null
        val deviceIds = im.inputDeviceIds ?: IntArray(0)
        for (id in deviceIds) {
            val device = im.getInputDevice(id) ?: continue
            val sources = device.sources
            val hasGamepadOrJoystickSource =
                (sources and InputDevice.SOURCE_GAMEPAD) == InputDevice.SOURCE_GAMEPAD ||
                (sources and InputDevice.SOURCE_JOYSTICK) == InputDevice.SOURCE_JOYSTICK
            if (!hasGamepadOrJoystickSource) continue

            val rejectReason = describeNonGamepadReason(device)
            if (rejectReason == null) {
                val devName = device.name?.trim().orEmpty().ifBlank { "Mando físico #$id" }
                autoDetectAndApplyControllerProfile(devName)
                return devName
            } else {
                TelemetryLogger.log(
                    "GAMEPAD",
                    "Ignorado dispositivo no-mando: '${device.name}' (id=${device.id}, motivo=$rejectReason)"
                )
            }
        }
        detectedControllerProfileName = "Estándar Android"
        return null
    }

    /**
     * Returns a deduplicated list of currently connected external/controller-like input devices
     * so the user can inspect what Android exposes and manually ignore false positives (e.g. watches).
     */
    fun scanDetectedInputDevices(context: Context): List<DetectedInputDeviceInfo> {
        val im = context.getSystemService(Context.INPUT_SERVICE) as? InputManager ?: return emptyList()
        val deviceIds = im.inputDeviceIds ?: IntArray(0)
        val byName = LinkedHashMap<String, DetectedInputDeviceInfo>()
        for (id in deviceIds) {
            val device = im.getInputDevice(id) ?: continue
            if (device.id <= 0 || device.isVirtual) continue
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1 && !device.isEnabled) continue

            val rawName = device.name?.trim().orEmpty()
            if (rawName.isBlank()) continue

            val sources = device.sources
            val hasGamepad = (sources and InputDevice.SOURCE_GAMEPAD) == InputDevice.SOURCE_GAMEPAD
            val hasJoystick = (sources and InputDevice.SOURCE_JOYSTICK) == InputDevice.SOURCE_JOYSTICK
            val hasDpad = (sources and InputDevice.SOURCE_DPAD) == InputDevice.SOURCE_DPAD
            val hasRotary = (sources and InputDevice.SOURCE_ROTARY_ENCODER) == InputDevice.SOURCE_ROTARY_ENCODER
            val isExternal = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                device.isExternal
            } else {
                hasGamepad || hasJoystick
            }

            // Show external Bluetooth/USB devices or any device advertising gamepad/joystick/dpad/rotary
            if (!isExternal && !hasGamepad && !hasJoystick && !hasDpad && !hasRotary) continue

            val supportedBtns = device.hasKeys(*CORE_GAMEPAD_KEYCODES).count { it }
            val userIgnored = isDeviceUserIgnored(rawName)
            val reason = describeNonGamepadReason(device)
            val recognized = reason == null

            val info = DetectedInputDeviceInfo(
                id = device.id,
                name = rawName,
                isGamepadSource = hasGamepad,
                isJoystickSource = hasJoystick,
                isExternal = isExternal,
                supportedGamepadButtons = supportedBtns,
                isRecognizedAsGamepad = recognized,
                isUserIgnored = userIgnored,
                rejectReason = reason
            )

            val key = rawName.lowercase()
            val existing = byName[key]
            if (existing == null ||
                (info.isRecognizedAsGamepad && !existing.isRecognizedAsGamepad) ||
                ((info.isGamepadSource || info.isJoystickSource) && !(existing.isGamepadSource || existing.isJoystickSource))
            ) {
                byName[key] = info
            }
        }
        return byName.values.sortedWith(
            compareByDescending<DetectedInputDeviceInfo> { it.isRecognizedAsGamepad }
                .thenByDescending { it.isUserIgnored }
                .thenByDescending { it.isGamepadSource || it.isJoystickSource }
                .thenBy { it.name.lowercase() }
        )
    }

    fun onKeyEvent(event: KeyEvent, onMaskChanged: (newMask: Int) -> Unit, onMenuTriggered: () -> Unit = {}): Boolean {
        if (isDeviceUserIgnored(event.device?.name)) {
            return false
        }
        // When in button mapping capture mode, strictly isolate and capture the key
        // DO NOT execute any emulator functions, shortcuts, or joypad inputs
        if (isCapturing()) {
            if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) {
                captureKey(event.keyCode)
            }
            return true
        }

        // Ignore transient held/released buttons immediately after launching a game from the library or ES-DE
        if (android.os.SystemClock.uptimeMillis() < ignoreInputUntilUptimeMs) {
            if (event.action == KeyEvent.ACTION_UP) {
                activeGameKeyDowns.remove(event.keyCode)
                isHotkeyPressed = false
            }
            return true
        }

        // Auto-detect controller profile only from verified physical gamepads (ignore watches/keyboards/etc.)
        if (isRealPhysicalGamepad(event.device)) {
            event.device?.name?.let { devName ->
                if (devName.isNotBlank() && detectedControllerProfileName == "Estándar Android") {
                    autoDetectAndApplyControllerProfile(devName)
                }
            }
        }

        // Track configured Hotkey activator button
        if (hotkeyButtonKeyCode != 0 && event.keyCode == hotkeyButtonKeyCode) {
            if (event.action == KeyEvent.ACTION_DOWN) {
                isHotkeyPressed = true
            } else if (event.action == KeyEvent.ACTION_UP) {
                isHotkeyPressed = false
            }
        }

        // HOTKEY COMBOS: Executed when holding configured Hotkey button + another button
        if (hotkeyButtonKeyCode != 0 &&
            isHotkeyPressed &&
            event.action == KeyEvent.ACTION_DOWN &&
            event.repeatCount == 0 &&
            event.keyCode != hotkeyButtonKeyCode
        ) {
            val matchedActions = hotkeyActionMap.entries
                .filter { (_, assignedCode) -> assignedCode != 0 && assignedCode == event.keyCode }
                .map { it.key }
            // Keep secondary SELECT+START -> PAUSE_MENU compatibility only when using default SELECT+START? Wait: only trigger explicitly mapped actions (or if default PAUSE_MENU=X and user hasn't cleared it)
            val hotkeyAction = matchedActions.firstOrNull()

            if (hotkeyAction != null) {
                TelemetryLogger.log("HOTKEY", "⚡ Hotkey combo activado: ${getKeyName(hotkeyButtonKeyCode)} + ${getKeyName(event.keyCode)} -> $hotkeyAction")
                if (hotkeyAction == HOTKEY_ACTION_PAUSE_MENU) {
                    onMenuTriggered()
                } else {
                    onHotkeyTriggered?.invoke(hotkeyAction)
                }
                return true
            }
        }

        if (menuButtonKeyCode != 0 &&
            event.keyCode == menuButtonKeyCode &&
            event.action == KeyEvent.ACTION_DOWN &&
            event.repeatCount == 0
        ) {
            onMenuTriggered()
            return true
        }

        val bit = getJoypadBitForKeyCode(event.keyCode)
        if (bit != 0) {
            if (event.action == KeyEvent.ACTION_DOWN) {
                activeGameKeyDowns.add(event.keyCode)
                val newMask = physicalMask or bit
                if (newMask != physicalMask) {
                    physicalMask = newMask
                    onMaskChanged(physicalMask)
                }
            } else if (event.action == KeyEvent.ACTION_UP) {
                // Only apply release if the button was pressed during gameplay (or already set in physicalMask)
                if (activeGameKeyDowns.remove(event.keyCode) || (physicalMask and bit) != 0) {
                    val newMask = physicalMask and bit.inv()
                    if (newMask != physicalMask) {
                        physicalMask = newMask
                        onMaskChanged(physicalMask)
                    }
                }
            }
            return true
        }
        return false
    }

    private fun readValidatedAxis(event: MotionEvent, axis: Int): Float {
        val device = event.device
        if (device != null) {
            val range = device.getMotionRange(axis, event.source)
                ?: device.getMotionRange(axis)
                ?: return 0f
            val value = event.getAxisValue(axis)
            val threshold = maxOf(0.18f, range.flat * 1.5f)
            return if (kotlin.math.abs(value) >= threshold) value else 0f
        }
        return event.getAxisValue(axis)
    }

    fun onGenericMotionEvent(event: MotionEvent, onMaskChanged: (newMask: Int) -> Unit): Boolean {
        // If capturing, detect analog trigger / D-pad axis movement to allow remapping L2/R2/D-pad
        if (isCapturing()) {
            val detectedKey = detectKeyCodeFromMotionEvent(event)
            if (detectedKey != 0) {
                captureKey(detectedKey)
            }
            return true // Strictly isolate motion from the emulator while mapping
        }

        if (android.os.SystemClock.uptimeMillis() < ignoreInputUntilUptimeMs) {
            return true
        }

        if (event.device != null && !isRealPhysicalGamepad(event.device)) {
            return false
        }

        val isJoystickOrGamepad = (event.source and android.view.InputDevice.SOURCE_JOYSTICK) == android.view.InputDevice.SOURCE_JOYSTICK ||
            (event.source and android.view.InputDevice.SOURCE_GAMEPAD) == android.view.InputDevice.SOURCE_GAMEPAD

        if (isJoystickOrGamepad && event.action == MotionEvent.ACTION_MOVE) {
            val x = readValidatedAxis(event, MotionEvent.AXIS_X)
            val y = readValidatedAxis(event, MotionEvent.AXIS_Y)
            val hatX = readValidatedAxis(event, MotionEvent.AXIS_HAT_X)
            val hatY = readValidatedAxis(event, MotionEvent.AXIS_HAT_Y)
            val lTrigger = readValidatedAxis(event, MotionEvent.AXIS_LTRIGGER)
            val rTrigger = readValidatedAxis(event, MotionEvent.AXIS_RTRIGGER)
            val brake = readValidatedAxis(event, MotionEvent.AXIS_BRAKE)
            val gas = readValidatedAxis(event, MotionEvent.AXIS_GAS)

            var dpadMask = 0
            val stickDeadzone = 0.42f
            val hatDeadzone = 0.50f
            val triggerThreshold = 0.45f

            // Map ONLY Left Analog Stick (AXIS_X/Y) and D-Pad Hat (AXIS_HAT_X/Y) to D-Pad.
            // Do NOT map AXIS_RX/RY here: on Android handhelds & controllers, unused/trigger RX/RY axes
            // often rest at -1.0 and trigger continuous phantom directional inputs.
            if (x < -stickDeadzone || hatX < -hatDeadzone) dpadMask = dpadMask or NativeLibretro.BTN_LEFT
            if (x > stickDeadzone || hatX > hatDeadzone) dpadMask = dpadMask or NativeLibretro.BTN_RIGHT
            if (y < -stickDeadzone || hatY < -hatDeadzone) dpadMask = dpadMask or NativeLibretro.BTN_UP
            if (y > stickDeadzone || hatY > hatDeadzone) dpadMask = dpadMask or NativeLibretro.BTN_DOWN
            if (lTrigger > triggerThreshold || brake > triggerThreshold) dpadMask = dpadMask or NativeLibretro.BTN_L2
            if (rTrigger > triggerThreshold || gas > triggerThreshold) dpadMask = dpadMask or NativeLibretro.BTN_R2

            val cleared = physicalMask and (
                NativeLibretro.BTN_UP or NativeLibretro.BTN_DOWN or
                NativeLibretro.BTN_LEFT or NativeLibretro.BTN_RIGHT or
                NativeLibretro.BTN_L2 or NativeLibretro.BTN_R2
            ).inv()
            val newMask = cleared or dpadMask
            if (physicalMask != newMask) {
                physicalMask = newMask
                onMaskChanged(physicalMask)
            }
            return true
        }
        return false
    }

    private var lastLibraryNavKeyTime = 0L

    fun isLibraryNavigationKey(keyCode: Int): Boolean {
        val btnAKey = keyMap[NativeLibretro.BTN_A] ?: KeyEvent.KEYCODE_BUTTON_A
        val btnBKey = keyMap[NativeLibretro.BTN_B] ?: KeyEvent.KEYCODE_BUTTON_B
        val btnXKey = keyMap[NativeLibretro.BTN_X] ?: KeyEvent.KEYCODE_BUTTON_X
        val btnYKey = keyMap[NativeLibretro.BTN_Y] ?: KeyEvent.KEYCODE_BUTTON_Y
        val btnUpKey = keyMap[NativeLibretro.BTN_UP] ?: KeyEvent.KEYCODE_DPAD_UP
        val btnDownKey = keyMap[NativeLibretro.BTN_DOWN] ?: KeyEvent.KEYCODE_DPAD_DOWN
        val btnLeftKey = keyMap[NativeLibretro.BTN_LEFT] ?: KeyEvent.KEYCODE_DPAD_LEFT
        val btnRightKey = keyMap[NativeLibretro.BTN_RIGHT] ?: KeyEvent.KEYCODE_DPAD_RIGHT
        val btnLKey = keyMap[NativeLibretro.BTN_L] ?: KeyEvent.KEYCODE_BUTTON_L1
        val btnRKey = keyMap[NativeLibretro.BTN_R] ?: KeyEvent.KEYCODE_BUTTON_R1
        return when (keyCode) {
            btnAKey, KeyEvent.KEYCODE_BUTTON_A, KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_NUMPAD_ENTER,
            btnBKey, KeyEvent.KEYCODE_BUTTON_B, KeyEvent.KEYCODE_BACK, KeyEvent.KEYCODE_ESCAPE,
            btnXKey, KeyEvent.KEYCODE_BUTTON_X,
            btnYKey, KeyEvent.KEYCODE_BUTTON_Y,
            btnUpKey, KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_W,
            btnDownKey, KeyEvent.KEYCODE_DPAD_DOWN, KeyEvent.KEYCODE_S,
            btnLeftKey, KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_A,
            btnRightKey, KeyEvent.KEYCODE_DPAD_RIGHT, KeyEvent.KEYCODE_D,
            btnLKey, KeyEvent.KEYCODE_BUTTON_L1, KeyEvent.KEYCODE_BUTTON_L2, KeyEvent.KEYCODE_PAGE_UP,
            btnRKey, KeyEvent.KEYCODE_BUTTON_R1, KeyEvent.KEYCODE_BUTTON_R2, KeyEvent.KEYCODE_PAGE_DOWN -> true
            else -> false
        }
    }

    fun getLibraryNavAction(event: KeyEvent): LibraryNavAction? {
        if (event.action != KeyEvent.ACTION_DOWN) return null
        val keyCode = event.keyCode
        val now = android.os.SystemClock.uptimeMillis()

        val btnAKey = keyMap[NativeLibretro.BTN_A] ?: KeyEvent.KEYCODE_BUTTON_A
        val btnBKey = keyMap[NativeLibretro.BTN_B] ?: KeyEvent.KEYCODE_BUTTON_B
        val btnXKey = keyMap[NativeLibretro.BTN_X] ?: KeyEvent.KEYCODE_BUTTON_X
        val btnYKey = keyMap[NativeLibretro.BTN_Y] ?: KeyEvent.KEYCODE_BUTTON_Y
        val btnUpKey = keyMap[NativeLibretro.BTN_UP] ?: KeyEvent.KEYCODE_DPAD_UP
        val btnDownKey = keyMap[NativeLibretro.BTN_DOWN] ?: KeyEvent.KEYCODE_DPAD_DOWN
        val btnLeftKey = keyMap[NativeLibretro.BTN_LEFT] ?: KeyEvent.KEYCODE_DPAD_LEFT
        val btnRightKey = keyMap[NativeLibretro.BTN_RIGHT] ?: KeyEvent.KEYCODE_DPAD_RIGHT
        val btnLKey = keyMap[NativeLibretro.BTN_L] ?: KeyEvent.KEYCODE_BUTTON_L1
        val btnRKey = keyMap[NativeLibretro.BTN_R] ?: KeyEvent.KEYCODE_BUTTON_R1

        val rawAction = when (keyCode) {
            btnAKey, KeyEvent.KEYCODE_BUTTON_A, KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_NUMPAD_ENTER -> LibraryNavAction.NAV_CONFIRM_A
            btnBKey, KeyEvent.KEYCODE_BUTTON_B, KeyEvent.KEYCODE_BACK, KeyEvent.KEYCODE_ESCAPE -> LibraryNavAction.NAV_BACK_B
            btnXKey, KeyEvent.KEYCODE_BUTTON_X -> LibraryNavAction.NAV_FAVORITE_X
            btnYKey, KeyEvent.KEYCODE_BUTTON_Y -> LibraryNavAction.NAV_SEARCH_Y
            btnUpKey, KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_W -> LibraryNavAction.NAV_UP
            btnDownKey, KeyEvent.KEYCODE_DPAD_DOWN, KeyEvent.KEYCODE_S -> LibraryNavAction.NAV_DOWN
            btnLeftKey, KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_A -> LibraryNavAction.NAV_LEFT
            btnRightKey, KeyEvent.KEYCODE_DPAD_RIGHT, KeyEvent.KEYCODE_D -> LibraryNavAction.NAV_RIGHT
            btnLKey, KeyEvent.KEYCODE_BUTTON_L1, KeyEvent.KEYCODE_BUTTON_L2, KeyEvent.KEYCODE_PAGE_UP -> LibraryNavAction.NAV_PAGE_PREV_L
            btnRKey, KeyEvent.KEYCODE_BUTTON_R1, KeyEvent.KEYCODE_BUTTON_R2, KeyEvent.KEYCODE_PAGE_DOWN -> LibraryNavAction.NAV_PAGE_NEXT_R
            else -> null
        } ?: return null

        val isDirectional = rawAction == LibraryNavAction.NAV_UP ||
                            rawAction == LibraryNavAction.NAV_DOWN ||
                            rawAction == LibraryNavAction.NAV_LEFT ||
                            rawAction == LibraryNavAction.NAV_RIGHT
        if (isDirectional) {
            // Prevent double-step when a controller emits both AXIS_HAT/Joystick MotionEvent and synthesized DPAD KeyEvent,
            // and pace held key-repeats smoothly one by one.
            val minInterval = if (event.repeatCount > 0) 150L else 120L
            if (now - lastMotionActionTime < 130L || now - lastLibraryNavKeyTime < minInterval) {
                return null
            }
            lastLibraryNavKeyTime = now
        } else if (event.repeatCount > 0) {
            return null
        }
        return rawAction
    }

    fun getLibraryNavActionFromMotionEvent(event: MotionEvent): LibraryNavAction? {
        if (event.device != null && !isRealPhysicalGamepad(event.device)) {
            return null
        }
        if ((event.source and android.view.InputDevice.SOURCE_JOYSTICK) != android.view.InputDevice.SOURCE_JOYSTICK ||
            event.action != MotionEvent.ACTION_MOVE
        ) {
            return null
        }
        val x = event.getAxisValue(MotionEvent.AXIS_X).let { if (Math.abs(it) > 0.2f) it else event.getAxisValue(MotionEvent.AXIS_HAT_X) }
        val y = event.getAxisValue(MotionEvent.AXIS_Y).let { if (Math.abs(it) > 0.2f) it else event.getAxisValue(MotionEvent.AXIS_HAT_Y) }

        // Hysteresis deadzone: require 0.50f to engage a step and < 0.28f to reset to neutral so analog stick jitter never double-steps
        val currentH = when {
            x < -0.50f -> -1
            x > 0.50f -> 1
            Math.abs(x) < 0.28f -> 0
            else -> lastStickHorizontal
        }
        val currentV = when {
            y < -0.50f -> -1
            y > 0.50f -> 1
            Math.abs(y) < 0.28f -> 0
            else -> lastStickVertical
        }
        val now = android.os.SystemClock.uptimeMillis()

        val action = if (currentH != 0 && (currentH != lastStickHorizontal || now - lastMotionActionTime > 210L)) {
            if (now - lastLibraryNavKeyTime < 120L) {
                lastStickHorizontal = currentH
                null
            } else {
                lastMotionActionTime = now
                lastStickHorizontal = currentH
                if (currentH < 0) LibraryNavAction.NAV_LEFT else LibraryNavAction.NAV_RIGHT
            }
        } else if (currentV != 0 && (currentV != lastStickVertical || now - lastMotionActionTime > 210L)) {
            if (now - lastLibraryNavKeyTime < 120L) {
                lastStickVertical = currentV
                null
            } else {
                lastMotionActionTime = now
                lastStickVertical = currentV
                if (currentV < 0) LibraryNavAction.NAV_UP else LibraryNavAction.NAV_DOWN
            }
        } else {
            if (currentH == 0) lastStickHorizontal = 0
            if (currentV == 0) lastStickVertical = 0
            null
        }
        return action
    }

    fun detectKeyCodeFromMotionEvent(event: MotionEvent): Int {
        if (event.action != MotionEvent.ACTION_MOVE) return 0
        val lTrigger = readValidatedAxis(event, MotionEvent.AXIS_LTRIGGER)
        val rTrigger = readValidatedAxis(event, MotionEvent.AXIS_RTRIGGER)
        val brake = readValidatedAxis(event, MotionEvent.AXIS_BRAKE)
        val gas = readValidatedAxis(event, MotionEvent.AXIS_GAS)
        val hatX = readValidatedAxis(event, MotionEvent.AXIS_HAT_X)
        val hatY = readValidatedAxis(event, MotionEvent.AXIS_HAT_Y)
        val x = readValidatedAxis(event, MotionEvent.AXIS_X)
        val y = readValidatedAxis(event, MotionEvent.AXIS_Y)

        if (lTrigger > 0.50f || brake > 0.50f) return KeyEvent.KEYCODE_BUTTON_L2
        if (rTrigger > 0.50f || gas > 0.50f) return KeyEvent.KEYCODE_BUTTON_R2
        if (hatX < -0.50f || x < -0.65f) return KeyEvent.KEYCODE_DPAD_LEFT
        if (hatX > 0.50f || x > 0.65f) return KeyEvent.KEYCODE_DPAD_RIGHT
        if (hatY < -0.50f || y < -0.65f) return KeyEvent.KEYCODE_DPAD_UP
        if (hatY > 0.50f || y > 0.65f) return KeyEvent.KEYCODE_DPAD_DOWN
        return 0
    }

    fun getKeyName(keyCode: Int): String {
        return when (keyCode) {
            0 -> "NINGUNO"
            KeyEvent.KEYCODE_BUTTON_A -> "BOTÓN A"
            KeyEvent.KEYCODE_BUTTON_B -> "BOTÓN B"
            KeyEvent.KEYCODE_BUTTON_C -> "BOTÓN C"
            KeyEvent.KEYCODE_BUTTON_X -> "BOTÓN X"
            KeyEvent.KEYCODE_BUTTON_Y -> "BOTÓN Y"
            KeyEvent.KEYCODE_BUTTON_Z -> "BOTÓN Z"
            KeyEvent.KEYCODE_BUTTON_L1 -> "GATILLO L1"
            KeyEvent.KEYCODE_BUTTON_R1 -> "GATILLO R1"
            KeyEvent.KEYCODE_BUTTON_L2 -> "GATILLO L2"
            KeyEvent.KEYCODE_BUTTON_R2 -> "GATILLO R2"
            KeyEvent.KEYCODE_BUTTON_THUMBL -> "STICK IZQ (L3)"
            KeyEvent.KEYCODE_BUTTON_THUMBR -> "STICK DER (R3)"
            KeyEvent.KEYCODE_BUTTON_START -> "START"
            KeyEvent.KEYCODE_BUTTON_SELECT -> "SELECT"
            KeyEvent.KEYCODE_BUTTON_MODE -> "BOTÓN HOME / GUÍA"
            KeyEvent.KEYCODE_DPAD_UP -> "CRUCETA ARRIBA"
            KeyEvent.KEYCODE_DPAD_DOWN -> "CRUCETA ABAJO"
            KeyEvent.KEYCODE_DPAD_LEFT -> "CRUCETA IZQUIERDA"
            KeyEvent.KEYCODE_DPAD_RIGHT -> "CRUCETA DERECHA"
            KeyEvent.KEYCODE_DPAD_CENTER -> "CRUCETA CENTRO"
            KeyEvent.KEYCODE_SPACE -> "ESPACIO"
            KeyEvent.KEYCODE_ENTER -> "ENTER"
            KeyEvent.KEYCODE_NUMPAD_ENTER -> "ENTER NUM"
            KeyEvent.KEYCODE_TAB -> "TAB"
            KeyEvent.KEYCODE_ESCAPE -> "ESC"
            KeyEvent.KEYCODE_SHIFT_LEFT -> "SHIFT IZQ"
            KeyEvent.KEYCODE_SHIFT_RIGHT -> "SHIFT DER"
            KeyEvent.KEYCODE_CTRL_LEFT -> "CTRL IZQ"
            KeyEvent.KEYCODE_CTRL_RIGHT -> "CTRL DER"
            KeyEvent.KEYCODE_ALT_LEFT -> "ALT IZQ"
            KeyEvent.KEYCODE_ALT_RIGHT -> "ALT DER"
            KeyEvent.KEYCODE_BACK -> "BOTÓN ATRÁS / BACK"
            KeyEvent.KEYCODE_DEL -> "RETROCESO (BACKSPACE)"
            else -> {
                val name = KeyEvent.keyCodeToString(keyCode)
                name.replace("KEYCODE_BUTTON_", "BOTÓN ")
                    .replace("KEYCODE_DPAD_", "CRUCETA ")
                    .replace("KEYCODE_", "")
            }
        }
    }

    private val perSystemKeyMaps = mutableMapOf<String, MutableMap<Int, Int>>()
    private var activeSystemTag: String? = null

    fun cleanSystemTag(tag: String?): String {
        return when (tag?.uppercase()) {
            null, "", "ALL", "GLOBAL" -> "GLOBAL"
            "GC", "GAMECUBE", "GCHD", "GAMECUBEHD", "GAMECUBE_HD", "NGC" -> "GC"
            "TRIFORCE", "SEGA_TRIFORCE", "SEGA-TRIFORCE", "SEGA TRIFORCE", "SEGATRIFORCE" -> "TRIFORCE"
            "WII", "NINTENDO_WII", "NINTENDOWII", "RVL" -> "WII"
            "PSX", "PLAYSTATION", "PS1" -> "PSX"
            "GENESIS", "MD", "MEGADRIVE", "SEGA_GENESIS", "MEGADRIVE_MSU", "MD_MSU", "MSUMD", "MSU-MD", "MEGADRIVE MSU", "MEGA DRIVE MSU" -> "GENESIS"
            "SATURN", "SEGA_SATURN", "SEGASATURN" -> "SATURN"
            "DREAMCAST", "DC", "SEGA_DREAMCAST" -> "DREAMCAST"
            "N64", "NINTENDO64", "NINTENDO_64" -> "N64"
            "SNES", "SFC", "SNES_MSU1", "MSU1", "SATELLAVIEW", "BSX", "BS-X", "SUFAMI", "SUFAMITURBO", "SUFAMI_TURBO" -> "SNES"
            "NES", "FC", "FAMICOM" -> "NES"
            "GBA", "AGB" -> "GBA"
            "GB", "DMG" -> "GB"
            "GBC", "CGB" -> "GBC"
            "NDS", "DS", "NINTENDODS" -> "NDS"
            "3DS", "N3DS", "NINTENDO_3DS", "NINTENDO3DS", "CITRA" -> "3DS"
            "PSP", "SONY_PSP", "SONY PSP", "PLAYSTATION PORTABLE", "PLAYSTATIONPORTABLE", "PPSSPP" -> "PSP"
            "NEOGEO", "NEOGEOCD", "NEOCD" -> "NEOGEO"
            "PCE", "TURBOGRAFX", "SGX", "PCECD", "PCENGINECD", "PCE-CD", "PCE_CD", "TGCD", "TG-CD", "TURBOGRAFXCD" -> "PCE"
            "SG1000", "SG-1000", "SEGA_SG1000", "SEGA-SG1000", "SEGA SG-1000", "SEGASG1000", "SC3000", "SC-3000" -> "SG1000"
            else -> tag.uppercase()
        }
    }

    fun setActiveSystemTag(tag: String?) {
        activeSystemTag = tag
        TelemetryLogger.log("INPUT", "Active input system set to: $tag")
    }

    fun getJoypadBitForKeyCode(keyCode: Int): Int {
        // Direct handling for dedicated Sega 6-button pads (C and Z buttons)
        if (keyCode == KeyEvent.KEYCODE_BUTTON_C) return NativeLibretro.BTN_A
        if (keyCode == KeyEvent.KEYCODE_BUTTON_Z) return NativeLibretro.BTN_R

        // If an active system has a custom mapping, check it first
        val sysKey = cleanSystemTag(activeSystemTag)
        if (sysKey != "GLOBAL") {
            val sysMap = perSystemKeyMaps[sysKey]
            if (sysMap != null) {
                for ((bit, mappedKey) in sysMap) {
                    if (mappedKey == keyCode && mappedKey != 0) return bit
                }
            } else {
                // Fallback a sistemas hermanos de la misma familia de controles (ej. GameCube para Triforce)
                val group = ControlsLayoutManager.getControlStyleGroup(sysKey)
                for (sib in ControlsLayoutManager.getSystemsInStyleGroup(group)) {
                    val sibMap = perSystemKeyMaps[cleanSystemTag(sib)]
                    if (sibMap != null) {
                        for ((bit, mappedKey) in sibMap) {
                            if (mappedKey == keyCode && mappedKey != 0) return bit
                        }
                    }
                }
            }
        }

        // Check global custom configured mapping
        for ((bit, mappedKey) in keyMap) {
            if (mappedKey == keyCode && mappedKey != 0) return bit
        }
        // Fallback for L2 / R2 triggers on physical gamepads
        if (keyCode == KeyEvent.KEYCODE_BUTTON_L2) return NativeLibretro.BTN_L2
        if (keyCode == KeyEvent.KEYCODE_BUTTON_R2) return NativeLibretro.BTN_R2

        // Check keyboard fallback for keyboards
        keyboardFallbackMap[keyCode]?.let { return it }

        // Unassigned physical buttons must remain completely empty (no action)
        return 0
    }

    fun setCustomMapping(joypadBit: Int, keyCode: Int, systemTag: String? = null, syncFamily: Boolean = true) {
        val sys = cleanSystemTag(systemTag)
        if (sys == "GLOBAL") {
            keyMap[joypadBit] = keyCode
            TelemetryLogger.log("INPUT", "Saved global mapping: joypadBit=$joypadBit -> keyCode=$keyCode (${getKeyName(keyCode)})")
        } else {
            if (syncFamily) {
                val group = ControlsLayoutManager.getControlStyleGroup(sys)
                val siblings = ControlsLayoutManager.getSystemsInStyleGroup(group)
                for (sib in siblings) {
                    val sibClean = cleanSystemTag(sib)
                    val sysMap = perSystemKeyMaps.getOrPut(sibClean) { mutableMapOf() }
                    sysMap[joypadBit] = keyCode
                }
                TelemetryLogger.log("INPUT", "Saved family (${group.displayName}) mapping: joypadBit=$joypadBit -> keyCode=$keyCode (${getKeyName(keyCode)})")
            } else {
                val sysMap = perSystemKeyMaps.getOrPut(sys) { mutableMapOf() }
                sysMap[joypadBit] = keyCode
                TelemetryLogger.log("INPUT", "Saved system ($sys) mapping: joypadBit=$joypadBit -> keyCode=$keyCode (${getKeyName(keyCode)})")
            }
        }
    }

    fun getMapping(joypadBit: Int, systemTag: String? = null): Int {
        val sys = cleanSystemTag(systemTag)
        if (sys != "GLOBAL") {
            perSystemKeyMaps[sys]?.get(joypadBit)?.let { if (it != 0) return it }
        }
        return keyMap[joypadBit] ?: 0
    }

    fun getAllMappings(systemTag: String? = null): Map<Int, Int> {
        val sys = cleanSystemTag(systemTag)
        if (sys == "GLOBAL") return keyMap.toMap()
        val merged = keyMap.toMutableMap()
        perSystemKeyMaps[sys]?.let { merged.putAll(it) }
        return merged
    }

    fun toJson(systemTag: String? = null): String {
        val sys = cleanSystemTag(systemTag)
        val source = if (sys == "GLOBAL") keyMap else (perSystemKeyMaps[sys] ?: emptyMap())
        val obj = JSONObject()
        for ((bit, code) in source) {
            obj.put(bit.toString(), code)
        }
        return obj.toString()
    }

    fun perSystemToJson(): String {
        val root = JSONObject()
        for ((sys, map) in perSystemKeyMaps) {
            val sysObj = JSONObject()
            for ((bit, code) in map) {
                sysObj.put(bit.toString(), code)
            }
            root.put(sys, sysObj)
        }
        return root.toString()
    }

    fun loadFromJson(jsonStr: String?) {
        if (jsonStr.isNullOrBlank()) return
        try {
            val obj = JSONObject(jsonStr)
            val keys = obj.keys()
            while (keys.hasNext()) {
                val bitStr = keys.next()
                val bit = bitStr.toIntOrNull() ?: continue
                val code = obj.getInt(bitStr)
                keyMap[bit] = code
            }
        } catch (e: Exception) {
            TelemetryLogger.logError("INPUT", "Failed to parse custom key mapping JSON", e)
        }
    }

    fun loadPerSystemFromJson(jsonStr: String?) {
        if (jsonStr.isNullOrBlank()) return
        try {
            val root = JSONObject(jsonStr)
            val sysKeys = root.keys()
            while (sysKeys.hasNext()) {
                val sys = sysKeys.next()
                val sysObj = root.optJSONObject(sys) ?: continue
                val targetMap = perSystemKeyMaps.getOrPut(cleanSystemTag(sys)) { mutableMapOf() }
                val bitKeys = sysObj.keys()
                while (bitKeys.hasNext()) {
                    val bitStr = bitKeys.next()
                    val bit = bitStr.toIntOrNull() ?: continue
                    val code = sysObj.getInt(bitStr)
                    targetMap[bit] = code
                }
            }
            TelemetryLogger.log("INPUT", "Loaded per-system key mappings for ${perSystemKeyMaps.size} systems")
        } catch (e: Exception) {
            TelemetryLogger.logError("INPUT", "Failed to parse per-system key mapping JSON", e)
        }
    }

    fun resetToDefaults(systemTag: String? = null, syncFamily: Boolean = true) {
        val sys = cleanSystemTag(systemTag)
        if (sys != "GLOBAL") {
            if (syncFamily) {
                val group = ControlsLayoutManager.getControlStyleGroup(sys)
                val siblings = ControlsLayoutManager.getSystemsInStyleGroup(group)
                for (sib in siblings) {
                    perSystemKeyMaps.remove(cleanSystemTag(sib))
                }
                TelemetryLogger.log("INPUT", "Reset custom button mappings for family: ${group.displayName}")
            } else {
                perSystemKeyMaps.remove(sys)
                TelemetryLogger.log("INPUT", "Reset custom button mappings for system: $sys")
            }
            return
        }
        keyMap[NativeLibretro.BTN_A] = KeyEvent.KEYCODE_BUTTON_A
        keyMap[NativeLibretro.BTN_B] = KeyEvent.KEYCODE_BUTTON_B
        keyMap[NativeLibretro.BTN_START] = KeyEvent.KEYCODE_BUTTON_START
        keyMap[NativeLibretro.BTN_SELECT] = KeyEvent.KEYCODE_BUTTON_SELECT
        keyMap[NativeLibretro.BTN_UP] = KeyEvent.KEYCODE_DPAD_UP
        keyMap[NativeLibretro.BTN_DOWN] = KeyEvent.KEYCODE_DPAD_DOWN
        keyMap[NativeLibretro.BTN_LEFT] = KeyEvent.KEYCODE_DPAD_LEFT
        keyMap[NativeLibretro.BTN_RIGHT] = KeyEvent.KEYCODE_DPAD_RIGHT
        keyMap[NativeLibretro.BTN_L] = KeyEvent.KEYCODE_BUTTON_L1
        keyMap[NativeLibretro.BTN_R] = KeyEvent.KEYCODE_BUTTON_R1
        keyMap[NativeLibretro.BTN_L2] = KeyEvent.KEYCODE_BUTTON_L2
        keyMap[NativeLibretro.BTN_R2] = KeyEvent.KEYCODE_BUTTON_R2
        keyMap[NativeLibretro.BTN_X] = KeyEvent.KEYCODE_BUTTON_X
        keyMap[NativeLibretro.BTN_Y] = KeyEvent.KEYCODE_BUTTON_Y
        keyMap[NativeLibretro.BTN_L3] = KeyEvent.KEYCODE_BUTTON_THUMBL
        keyMap[NativeLibretro.BTN_R3] = KeyEvent.KEYCODE_BUTTON_THUMBR
        keyMap[NativeLibretro.BTN_TURBO] = 0
        keyMap[NativeLibretro.BTN_REWIND] = 0
        TelemetryLogger.log("INPUT", "Button mappings reset to default layout.")
    }

    fun getSystemActionNames(systemTag: String?): List<Pair<String, Int>> {
        val sys = cleanSystemTag(systemTag)
        return when (sys) {
            "GC" -> listOf(
                "🟢 Botón A (Verde Principal)" to NativeLibretro.BTN_A,
                "🔴 Botón B (Rojo)" to NativeLibretro.BTN_B,
                "⚪ Botón X (Gris Lateral)" to NativeLibretro.BTN_X,
                "⚪ Botón Y (Gris Superior)" to NativeLibretro.BTN_Y,
                "🟣 Botón Z (Morado)" to NativeLibretro.BTN_L2,
                "🎮 Gatillo L (Analógico Izq)" to NativeLibretro.BTN_L,
                "🎮 Gatillo R (Analógico Der)" to NativeLibretro.BTN_R,
                "▶️ START / PAUSA" to NativeLibretro.BTN_START,
                "⬆️ Cruceta D-Pad ARRIBA" to NativeLibretro.BTN_UP,
                "⬇️ Cruceta D-Pad ABAJO" to NativeLibretro.BTN_DOWN,
                "⬅️ Cruceta D-Pad IZQUIERDA" to NativeLibretro.BTN_LEFT,
                "➡️ Cruceta D-Pad DERECHA" to NativeLibretro.BTN_RIGHT,
                "⚡ Turbo / Avance Rápido" to NativeLibretro.BTN_TURBO,
                "⏪ Rebobinado / Rewind" to NativeLibretro.BTN_REWIND
            )
            "TRIFORCE" -> listOf(
                "🪙 Insertar Moneda (Triforce Coin / SELECT)" to NativeLibretro.BTN_SELECT,
                "▶️ START / Iniciar Partida" to NativeLibretro.BTN_START,
                "🟢 Botón A ( Acción Principal / Pase / Objeto )" to NativeLibretro.BTN_A,
                "🔴 Botón B ( Acción Secundaria / Tiro / Derrape )" to NativeLibretro.BTN_B,
                "⚪ Botón X ( Acción Lateral / Cambio Vista )" to NativeLibretro.BTN_X,
                "⚪ Botón Y ( Acción Superior / Sprint )" to NativeLibretro.BTN_Y,
                "🟣 Botón Z ( Servicio / VS. Cancel )" to NativeLibretro.BTN_L2,
                "🎮 Gatillo L ( Pedal Freno / Analógico Izq )" to NativeLibretro.BTN_L,
                "🎮 Gatillo R ( Pedal Acelerador / Analógico Der )" to NativeLibretro.BTN_R,
                "🔧 Menú Test Arcade (Triforce Test / L3)" to NativeLibretro.BTN_L3,
                "⬆️ Cruceta D-Pad ARRIBA" to NativeLibretro.BTN_UP,
                "⬇️ Cruceta D-Pad ABAJO" to NativeLibretro.BTN_DOWN,
                "⬅️ Cruceta D-Pad IZQUIERDA" to NativeLibretro.BTN_LEFT,
                "➡️ Cruceta D-Pad DERECHA" to NativeLibretro.BTN_RIGHT,
                "⚡ Turbo / Avance Rápido" to NativeLibretro.BTN_TURBO,
                "⏪ Rebobinado / Rewind" to NativeLibretro.BTN_REWIND
            )
            "WII" -> listOf(
                "⚪ Wiimote Botón A (Frontal)" to NativeLibretro.BTN_A,
                "🎯 Wiimote Gatillo B (Trasero)" to NativeLibretro.BTN_B,
                "1️⃣ Wiimote Botón 1" to NativeLibretro.BTN_START,
                "2️⃣ Wiimote Botón 2" to NativeLibretro.BTN_SELECT,
                "➕ Wiimote Botón Más (+)" to NativeLibretro.BTN_R2,
                "➖ Wiimote Botón Menos (-)" to NativeLibretro.BTN_L2,
                "🏠 Wiimote Botón HOME (Menú)" to NativeLibretro.BTN_X,
                "📳 Wiimote Agitar / Sacudida (Shake)" to NativeLibretro.BTN_Y,
                "🕹️ Nunchuk Gatillo C" to NativeLibretro.BTN_L,
                "🕹️ Nunchuk Gatillo Z" to NativeLibretro.BTN_R,
                "🔄 Alternar Orientación Wiimote" to NativeLibretro.BTN_TURBO,
                "⬆️ Cruceta Wiimote ARRIBA" to NativeLibretro.BTN_UP,
                "⬇️ Cruceta Wiimote ABAJO" to NativeLibretro.BTN_DOWN,
                "⬅️ Cruceta Wiimote IZQUIERDA" to NativeLibretro.BTN_LEFT,
                "➡️ Cruceta Wiimote DERECHA" to NativeLibretro.BTN_RIGHT,
                "⏪ Rebobinado / Rewind" to NativeLibretro.BTN_REWIND
            )
            "PSX" -> listOf(
                "❌ Botón Cruz (X)" to NativeLibretro.BTN_B,
                "⭕ Botón Círculo (O)" to NativeLibretro.BTN_A,
                "🔲 Botón Cuadrado (□)" to NativeLibretro.BTN_Y,
                "🔺 Botón Triángulo (Δ)" to NativeLibretro.BTN_X,
                "🎮 Gatillo L1" to NativeLibretro.BTN_L,
                "🎮 Gatillo R1" to NativeLibretro.BTN_R,
                "🎮 Gatillo L2" to NativeLibretro.BTN_L2,
                "🎮 Gatillo R2" to NativeLibretro.BTN_R2,
                "▶️ START" to NativeLibretro.BTN_START,
                "🔘 SELECT" to NativeLibretro.BTN_SELECT,
                "⬆️ Cruceta ARRIBA" to NativeLibretro.BTN_UP,
                "⬇️ Cruceta ABAJO" to NativeLibretro.BTN_DOWN,
                "⬅️ Cruceta IZQUIERDA" to NativeLibretro.BTN_LEFT,
                "➡️ Cruceta DERECHA" to NativeLibretro.BTN_RIGHT,
                "⚡ Turbo" to NativeLibretro.BTN_TURBO,
                "⏪ Rebobinado" to NativeLibretro.BTN_REWIND
            )
            "GENESIS", "SATURN" -> listOf(
                "🔴 Botón A" to NativeLibretro.BTN_Y,
                "🟡 Botón B" to NativeLibretro.BTN_B,
                "🔵 Botón C" to NativeLibretro.BTN_A,
                "⚪ Botón X" to NativeLibretro.BTN_L,
                "⚪ Botón Y" to NativeLibretro.BTN_X,
                "⚪ Botón Z" to NativeLibretro.BTN_R,
                "▶️ START" to NativeLibretro.BTN_START,
                "🔘 MODE" to NativeLibretro.BTN_SELECT,
                "⬆️ Cruceta ARRIBA" to NativeLibretro.BTN_UP,
                "⬇️ Cruceta ABAJO" to NativeLibretro.BTN_DOWN,
                "⬅️ Cruceta IZQUIERDA" to NativeLibretro.BTN_LEFT,
                "➡️ Cruceta DERECHA" to NativeLibretro.BTN_RIGHT,
                "⚡ Turbo" to NativeLibretro.BTN_TURBO,
                "⏪ Rebobinado" to NativeLibretro.BTN_REWIND
            )
            "DREAMCAST" -> listOf(
                "🟢 Botón A" to NativeLibretro.BTN_A,
                "🔴 Botón B" to NativeLibretro.BTN_B,
                "🟡 Botón X" to NativeLibretro.BTN_X,
                "🔵 Botón Y" to NativeLibretro.BTN_Y,
                "🎮 Gatillo L" to NativeLibretro.BTN_L,
                "🎮 Gatillo R" to NativeLibretro.BTN_R,
                "▶️ START" to NativeLibretro.BTN_START,
                "⬆️ Cruceta ARRIBA" to NativeLibretro.BTN_UP,
                "⬇️ Cruceta ABAJO" to NativeLibretro.BTN_DOWN,
                "⬅️ Cruceta IZQUIERDA" to NativeLibretro.BTN_LEFT,
                "➡️ Cruceta DERECHA" to NativeLibretro.BTN_RIGHT,
                "⚡ Turbo" to NativeLibretro.BTN_TURBO,
                "⏪ Rebobinado" to NativeLibretro.BTN_REWIND
            )
            "N64" -> listOf(
                "🟢 Botón A" to NativeLibretro.BTN_A,
                "🔴 Botón B" to NativeLibretro.BTN_B,
                "🟣 Gatillo Z" to NativeLibretro.BTN_L2,
                "🎮 Botón L" to NativeLibretro.BTN_L,
                "🎮 Botón R" to NativeLibretro.BTN_R,
                "🟡 Botón C-Arriba" to NativeLibretro.BTN_X,
                "🟡 Botón C-Abajo" to NativeLibretro.BTN_Y,
                "🟡 Botón C-Izquierda" to NativeLibretro.BTN_SELECT,
                "🟡 Botón C-Derecha" to NativeLibretro.BTN_R2,
                "▶️ START" to NativeLibretro.BTN_START,
                "⬆️ Cruceta D-Pad ARRIBA" to NativeLibretro.BTN_UP,
                "⬇️ Cruceta D-Pad ABAJO" to NativeLibretro.BTN_DOWN,
                "⬅️ Cruceta D-Pad IZQUIERDA" to NativeLibretro.BTN_LEFT,
                "➡️ Cruceta D-Pad DERECHA" to NativeLibretro.BTN_RIGHT,
                "⚡ Turbo" to NativeLibretro.BTN_TURBO,
                "⏪ Rebobinado" to NativeLibretro.BTN_REWIND
            )
            "3DS", "N3DS" -> listOf(
                "🔴 Botón A (Derecha)" to NativeLibretro.BTN_A,
                "🟡 Botón B (Abajo)" to NativeLibretro.BTN_B,
                "🔵 Botón X (Arriba)" to NativeLibretro.BTN_X,
                "🟢 Botón Y (Izquierda)" to NativeLibretro.BTN_Y,
                "🎮 Gatillo L1 (L)" to NativeLibretro.BTN_L,
                "🎮 Gatillo R1 (R)" to NativeLibretro.BTN_R,
                "🎮 Gatillo L2 (ZL)" to NativeLibretro.BTN_L2,
                "🎮 Gatillo R2 (ZR)" to NativeLibretro.BTN_R2,
                "▶️ START" to NativeLibretro.BTN_START,
                "🔘 SELECT" to NativeLibretro.BTN_SELECT,
                "🏠 Botón HOME" to NativeLibretro.BTN_L3,
                "⬆️ Cruceta D-Pad ARRIBA" to NativeLibretro.BTN_UP,
                "⬇️ Cruceta D-Pad ABAJO" to NativeLibretro.BTN_DOWN,
                "⬅️ Cruceta D-Pad IZQUIERDA" to NativeLibretro.BTN_LEFT,
                "➡️ Cruceta D-Pad DERECHA" to NativeLibretro.BTN_RIGHT,
                "⚡ Turbo / Avance Rápido" to NativeLibretro.BTN_TURBO,
                "⏪ Rebobinado / Rewind" to NativeLibretro.BTN_REWIND
            )
            else -> listOf(
                "Botón A" to NativeLibretro.BTN_A,
                "Botón B" to NativeLibretro.BTN_B,
                "Botón X" to NativeLibretro.BTN_X,
                "Botón Y" to NativeLibretro.BTN_Y,
                "Cruceta ARRIBA" to NativeLibretro.BTN_UP,
                "Cruceta ABAJO" to NativeLibretro.BTN_DOWN,
                "Cruceta IZQUIERDA" to NativeLibretro.BTN_LEFT,
                "Cruceta DERECHA" to NativeLibretro.BTN_RIGHT,
                "START" to NativeLibretro.BTN_START,
                "SELECT" to NativeLibretro.BTN_SELECT,
                "Gatillo L (L1)" to NativeLibretro.BTN_L,
                "Gatillo R (R1)" to NativeLibretro.BTN_R,
                "Gatillo L2" to NativeLibretro.BTN_L2,
                "Gatillo R2" to NativeLibretro.BTN_R2,
                "⚡ Turbo / Avance Rápido" to NativeLibretro.BTN_TURBO,
                "⏪ Rebobinar / Rewind" to NativeLibretro.BTN_REWIND
            )
        }
    }

    fun reset() {
        physicalMask = 0
        isHotkeyPressed = false
        activeGameKeyDowns.clear()
        lastStickHorizontal = 0
        lastStickVertical = 0
    }
}

