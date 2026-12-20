package com.example

import androidx.annotation.Keep

@Keep
class NativeLibretro {

    companion object {
        init {
            try {
                System.loadLibrary("libretro_bridge")
            } catch (e: UnsatisfiedLinkError) {
                e.printStackTrace()
            }
        }

        // Button bitmasks corresponding to Libretro Joypad IDs
        const val BTN_B      = 1 shl 0
        const val BTN_Y      = 1 shl 1
        const val BTN_SELECT = 1 shl 2
        const val BTN_START  = 1 shl 3
        const val BTN_UP     = 1 shl 4
        const val BTN_DOWN   = 1 shl 5
        const val BTN_LEFT   = 1 shl 6
        const val BTN_RIGHT  = 1 shl 7
        const val BTN_A      = 1 shl 8
        const val BTN_X      = 1 shl 9
        const val BTN_L      = 1 shl 10
        const val BTN_R      = 1 shl 11
        const val BTN_L2     = 1 shl 12
        const val BTN_R2     = 1 shl 13
        const val BTN_L3     = 1 shl 14
        const val BTN_R3     = 1 shl 15
        const val BTN_TURBO  = 1 shl 16
        const val BTN_REWIND = 1 shl 17
    }

    external fun nativeInit(systemDir: String, saveDir: String)
    external fun nativeLoadCore(corePath: String): Boolean
    external fun nativeGetCoreInfo(): CoreInfo?
    external fun nativeLoadGame(romData: ByteArray?, romPath: String?): Boolean
    external fun nativeRunFrame()
    external fun nativeReset()
    external fun nativeUnloadGame()
    external fun nativeUnloadCore()
    external fun nativePrepareStop()
    external fun nativeSetCrashLogPaths(crashReportPath: String, dailyLogPath: String)
    external fun nativeSetJoypadState(buttonMask: Int)
    external fun nativeSetAnalogStick(port: Int, stickId: Int, x: Float, y: Float)
    external fun nativeGetAudioSamples(outSamples: ShortArray): Int
    external fun nativeGetVideoWidth(): Int
    external fun nativeGetVideoHeight(): Int
    external fun nativeGetCoreRotation(): Int
    external fun nativeGetVideoAspectRatio(): Float
    external fun nativeGetAudioSampleRate(): Int
    external fun nativeSaveState(filePath: String): Boolean
    external fun nativeLoadState(filePath: String): Boolean
    external fun nativeSaveSRAM(filePath: String): Boolean
    external fun nativeLoadSRAM(filePath: String): Boolean
    external fun nativeGetSRAMSize(): Long
    external fun nativeSetPalette(paletteId: Int)
    external fun nativeSetCpuOverclock(multiplier: Float)
    external fun nativeSetSkipBios(skip: Boolean)
    external fun nativeSetSystemDirectory(path: String)
    external fun nativeSetSaveDirectory(path: String)
    external fun nativeSetCoreResolutionScale(scale: Int)
    external fun nativeSetSelectedBios(systemKey: String, biosFileName: String)
    external fun nativeRenderToBitmap(bitmap: android.graphics.Bitmap): Boolean
    external fun nativeSetSurface(surface: android.view.Surface?)
    external fun nativeHasSurface(): Boolean
    external fun nativeIsHwRenderActive(): Boolean
    external fun nativeGetTelemetryLogs(): String
    external fun nativeClearTelemetryLogs()
    external fun nativeCheatReset()
    external fun nativeCheatSet(index: Int, enabled: Boolean, code: String): Boolean
    external fun nativeRewindReset()
    external fun nativeRecordRewindFrame(): Boolean
    external fun nativeRewindStep(): Boolean
    external fun nativeSetPointerInput(x: Int, y: Int, pressed: Boolean)
    external fun nativeGetLastError(): String
    external fun nativeGetAvFps(): Double
    external fun nativeSetSaturnLanguage(language: String)
    external fun nativeSetBiosLanguage(language: String)
    external fun nativeSetDreamcastSettings(region: String, language: String, bootToBios: Boolean)
    external fun nativeSetWiiSettings(sensorBarPosition: String, wiimoteMode: String)
    external fun nativeGetOsdMetrics(): FloatArray?
    external fun nativeRaSetConfig(enabled: Boolean, hardcore: Boolean, username: String, token: String)
    external fun nativeRaLoadGame(consoleId: Int, romPath: String?, romData: ByteArray?): Boolean
    external fun nativeRaUnloadGame()
    external fun nativeRaOnHttpResponse(requestId: Long, statusCode: Int, bodyBytes: ByteArray)
    external fun nativeRaGetGameAchievementsJson(): String
    external fun nativeRaGenerateHash(consoleId: Int, romPath: String?, romData: ByteArray?): String
}
