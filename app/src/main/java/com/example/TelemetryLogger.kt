package com.example

import com.aistudio.sega32x.emulator.BuildConfig
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Environment
import android.util.Log
import android.widget.Toast
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileWriter
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.ConcurrentLinkedDeque
import java.util.concurrent.ConcurrentLinkedQueue
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean

object TelemetryLogger {

    private const val TAG = "GameBoyTelemetry"
    private const val MAX_LOG_ENTRIES = 2500
    private const val MAX_CLIPBOARD_CHARS = 350_000
    private const val CRASH_REPORT_FILENAME = "crash_report.log"

    private val logQueue = ConcurrentLinkedDeque<String>()
    private val pendingDiskLines = ConcurrentLinkedQueue<Pair<String, String>>() // Pair(dateKey, formattedLine)
    private val isWriting = AtomicBoolean(false)
    private val formatLock = Any()
    private val timeFormat = SimpleDateFormat("HH:mm:ss.SSS", Locale.US)
    private val dateKeyFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    private val fullDateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US)
    private val fileExecutor = Executors.newSingleThreadExecutor()

    private val nativeSyncLock = Any()
    private var lastSyncedNativeLines: List<String> = emptyList()

    private var appContext: Context? = null
    private var crashLogFile: File? = null
    private var lastCrashReport: String? = null

    private fun currentTimeString(date: Date = Date()): String = synchronized(formatLock) {
        timeFormat.format(date)
    }

    private fun currentDateKey(date: Date = Date()): String = synchronized(formatLock) {
        dateKeyFormat.format(date)
    }

    private fun currentFullDateString(date: Date = Date()): String = synchronized(formatLock) {
        fullDateFormat.format(date)
    }

    fun getLogsDirectory(context: Context? = appContext): File {
        // 1. Prefer user-visible external folder: /storage/emulated/0/RetroEMU/Logs
        try {
            if (Environment.getExternalStorageState() == Environment.MEDIA_MOUNTED) {
                val externalDir = File(Environment.getExternalStorageDirectory(), "RetroEMU/Logs")
                if (externalDir.exists() || externalDir.mkdirs()) {
                    if (externalDir.isDirectory && externalDir.canWrite()) {
                        return externalDir
                    }
                }
            }
        } catch (_: Exception) {
            // Fall through to app-scoped storage
        }

        // 2. Fallback: app-scoped external storage (.../Android/data/<pkg>/files/Logs)
        try {
            val extAppFiles = context?.getExternalFilesDir(null)
            if (extAppFiles != null) {
                val extAppLogs = File(extAppFiles, "Logs")
                if ((extAppLogs.exists() || extAppLogs.mkdirs()) && extAppLogs.canWrite()) {
                    return extAppLogs
                }
            }
        } catch (_: Exception) {
            // Fall through to internal storage
        }

        // 3. Final guaranteed fallback: internal filesDir/Logs
        val internalBase = context?.filesDir ?: File("/tmp")
        return File(internalBase, "Logs").apply { mkdirs() }
    }

    fun getLogsDirectoryDisplayPath(context: Context? = appContext): String {
        val dir = getLogsDirectory(context)
        val extRoot = try {
            Environment.getExternalStorageDirectory().absolutePath
        } catch (_: Exception) {
            ""
        }
        return if (extRoot.isNotEmpty() && dir.absolutePath.startsWith(extRoot)) {
            dir.absolutePath.removePrefix(extRoot).trimStart('/')
        } else {
            "Logs"
        }
    }

    fun getDailyLogFile(date: Date = Date(), context: Context? = appContext): File {
        val dir = getLogsDirectory(context)
        return File(dir, "${currentDateKey(date)}.log")
    }

    fun getTodayLogFile(context: Context? = appContext): File = getDailyLogFile(Date(), context)

    fun listDailyLogFiles(context: Context? = appContext): List<File> {
        val foundByName = linkedMapOf<String, File>()
        val candidateDirs = buildList {
            add(getLogsDirectory(context))
            context?.getExternalFilesDir(null)?.let { add(File(it, "Logs")) }
            context?.filesDir?.let { add(File(it, "Logs")) }
        }.distinctBy { it.absolutePath }

        for (dir in candidateDirs) {
            if (!dir.exists() || !dir.isDirectory) continue
            dir.listFiles()
                ?.filter {
                    it.isFile &&
                        it.name.endsWith(".log", ignoreCase = true) &&
                        !it.name.equals(CRASH_REPORT_FILENAME, ignoreCase = true)
                }
                ?.forEach { file ->
                    if (!foundByName.containsKey(file.name)) {
                        foundByName[file.name] = file
                    }
                }
        }
        return foundByName.values.sortedByDescending { it.name }
    }

    fun isBiosLogLine(line: String): Boolean {
        val upper = line.uppercase(Locale.US)
        return upper.contains("[BIOS") ||
            upper.contains("BIOS") ||
            upper.contains("SCPH") ||
            upper.contains("DC_BOOT") ||
            upper.contains("DC_FLASH") ||
            upper.contains("SATURN_BIOS") ||
            upper.contains("SEGA_101") ||
            upper.contains("MPR-17933") ||
            upper.contains("GBA_BIOS") ||
            upper.contains("GB_BIOS") ||
            upper.contains("GBC_BIOS") ||
            upper.contains("BIOS7") ||
            upper.contains("BIOS9") ||
            upper.contains("FIRMWARE") ||
            upper.contains("SYSCARD") ||
            upper.contains("STBIOS") ||
            upper.contains("NEOGEO.ZIP") ||
            upper.contains("FAST BOOT") ||
            upper.contains("SKIP_BIOS") ||
            upper.contains("SKIPBIOS") ||
            upper.contains("IPL.BIN") ||
            upper.contains("DISKSYS.ROM") ||
            upper.contains("PANAFZ") ||
            upper.contains("LYNXBOOT") ||
            upper.contains("AWBIOS") ||
            upper.contains("NAOMI")
    }

    fun isRaLogLine(line: String): Boolean {
        val upper = line.uppercase(Locale.US)
        return upper.contains("[RA]") ||
            upper.contains("[RA_") ||
            upper.contains("RETROACHIEVEMENTS") ||
            upper.contains("[RCHEEVOS]") ||
            upper.contains("🏆")
    }

    private fun buildDailyFileHeader(dateKey: String): String = buildString {
        appendLine("==========================================")
        appendLine("🎮 RETROEMU DELUXE - REGISTRO DIARIO ($dateKey)")
        appendLine("App Version: v${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})")
        appendLine("Started: ${currentFullDateString()}")
        appendLine("Device: ${Build.MANUFACTURER} ${Build.MODEL} (Android ${Build.VERSION.RELEASE}, API ${Build.VERSION.SDK_INT})")
        appendLine("ABIs: ${Build.SUPPORTED_ABIS.joinToString(", ")}")
        appendLine("==========================================")
    }

    private fun ensureDailyHeaderIfNew(file: File, dateKey: String) {
        file.parentFile?.mkdirs()
        if (!file.exists() || file.length() == 0L) {
            FileWriter(file, true).use { writer ->
                writer.append(buildDailyFileHeader(dateKey))
            }
        }
    }

    fun init(context: Context) {
        appContext = context.applicationContext
        try {
            val internalLogsDir = File(context.filesDir, "Logs").apply { mkdirs() }
            crashLogFile = File(internalLogsDir, CRASH_REPORT_FILENAME)

            // Read last crash report if exists (either from Java uncaught crash or native signal handler)
            if (crashLogFile?.exists() == true && crashLogFile!!.length() > 0) {
                lastCrashReport = crashLogFile!!.readText()
            }

            // Do NOT reload old entries from today's daily .log file into logQueue:
            // on-screen & clipboard logs stay strictly per-session so "Limpiar" remains clean across launches,
            // while the daily .log file on disk continues accumulating all historical entries.
            val todayFile = getTodayLogFile(context)

            try {
                NativeLibretro().nativeSetCrashLogPaths(
                    crashLogFile?.absolutePath ?: "",
                    todayFile.absolutePath
                )
            } catch (_: Throwable) {
                // Native library may load slightly later; GameBoyViewModel.init also syncs these paths
            }

            // Install Global Crash Handler to record uncaught exceptions & crash logs
            val defaultHandler = Thread.getDefaultUncaughtExceptionHandler()
            Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
                try {
                    handleUncaughtException(thread, throwable)
                } catch (e: Exception) {
                    Log.e(TAG, "Failed in custom uncaught exception handler", e)
                } finally {
                    defaultHandler?.uncaughtException(thread, throwable)
                }
            }

            log("INIT", "=== App Launched / Resumed on Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT}) ===")
            log("DEVICE", "Model: ${Build.MANUFACTURER} ${Build.MODEL} | ABIs: ${Build.SUPPORTED_ABIS.joinToString(", ")}")
            log("LOGS", "Archivo diario activo: ${getLogsDirectoryDisplayPath(context)}/${todayFile.name}")
            if (!lastCrashReport.isNullOrBlank()) {
                log("CRASH_ALERT", "Se detectó un reporte de crash de la sesión anterior (ver sección de reporte en el log)")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Init telemetry failed", e)
        }
    }

    private fun handleUncaughtException(thread: Thread, throwable: Throwable) {
        val sw = StringWriter()
        val pw = PrintWriter(sw)
        throwable.printStackTrace(pw)
        val stackTrace = sw.toString()

        val now = Date()
        val dateKey = currentDateKey(now)
        val timestamp = currentFullDateString(now)
        val crashText = buildString {
            appendLine("==========================================")
            appendLine("💥 UNCAUGHT CRASH REPORT")
            appendLine("Timestamp: $timestamp")
            appendLine("Thread: ${thread.name} (ID: ${thread.id})")
            appendLine("Exception: ${throwable.javaClass.name}: ${throwable.localizedMessage}")
            appendLine("----------------- STACKTRACE -----------------")
            appendLine(stackTrace)
            appendLine("==========================================")
        }

        Log.e(TAG, crashText, throwable)

        // Synchronous write to crash report and today's daily .log file before process termination
        try {
            crashLogFile?.let { file ->
                file.parentFile?.mkdirs()
                file.writeText(crashText)
            }
            val dailyFile = getDailyLogFile(now)
            ensureDailyHeaderIfNew(dailyFile, dateKey)
            FileWriter(dailyFile, true).use { writer ->
                writer.appendLine(crashText)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to write crash to disk", e)
        }
    }

    /**
     * Clears ONLY the on-screen log viewer buffer.
     * The daily .log file on disk is NEVER deleted or truncated and continues accumulating all entries.
     */
    fun clear() {
        try {
            logQueue.clear()
            lastCrashReport = null
            val now = Date()
            val dateKey = currentDateKey(now)
            val marker = "[${currentTimeString(now)}][LOGS] --- Pantalla de logs limpiada por el usuario (el archivo diario continúa registrando) ---"
            pendingDiskLines.add(dateKey to marker)
            flushPendingLogsToDisk()
            fileExecutor.execute {
                try {
                    crashLogFile?.let { if (it.exists()) it.delete() }
                } catch (e: Exception) {
                    Log.e(TAG, "Error clearing crash alert file", e)
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error clearing on-screen logs", e)
        }
    }

    fun log(tag: String, message: String) {
        try {
            val now = Date()
            val dateKey = currentDateKey(now)
            val timestamp = currentTimeString(now)
            val formatted = "[$timestamp][$tag] $message"
            Log.i(TAG, formatted)

            logQueue.add(formatted)
            while (logQueue.size > MAX_LOG_ENTRIES) {
                logQueue.poll()
            }

            val isCritical = tag in listOf(
                "ROM", "BIOS", "HW_RENDER", "HW_SURFACE", "CORE", "ENV", "GAME",
                "RUN_ERR", "GAME_ERR", "INIT", "SETTINGS", "EMU", "STOP_FLOW",
                "NAV", "SURFACE_LIFE", "LIFECYCLE", "CRASH_ALERT",
                "RA", "RA_UNLOCK", "RA_HASH"
            )
            persistLogLine(dateKey, formatted, forceImmediate = isCritical)
        } catch (e: Exception) {
            Log.e(TAG, "Logging exception", e)
        }
    }

    fun logError(tag: String, message: String, throwable: Throwable? = null) {
        try {
            val now = Date()
            val dateKey = currentDateKey(now)
            val timestamp = currentTimeString(now)
            val errSuffix = if (throwable != null) {
                val sw = StringWriter()
                throwable.printStackTrace(PrintWriter(sw))
                " | Exception: ${throwable.localizedMessage ?: throwable.javaClass.simpleName}\nStack: ${sw.toString().take(600)}"
            } else ""
            val formatted = "[$timestamp][ERROR][$tag] $message$errSuffix"
            Log.e(TAG, formatted, throwable)

            logQueue.add(formatted)
            while (logQueue.size > MAX_LOG_ENTRIES) {
                logQueue.poll()
            }

            persistLogLine(dateKey, formatted, forceImmediate = true)
        } catch (e: Exception) {
            Log.e(TAG, "Logging error exception", e)
        }
    }

    /**
     * Persists any new native Libretro NDK lines into today's daily .log file without duplicates.
     * Call before clearing native logs, on game stop/background, and before sharing the daily file.
     */
    fun appendNativeLogsToDailyFile(nativeLogs: String?, resetTrackerAfter: Boolean = false) {
        try {
            val newLines = synchronized(nativeSyncLock) {
                val incoming = nativeLogs
                    ?.lines()
                    ?.map { it.trimEnd() }
                    ?.filter { it.isNotBlank() }
                    ?: emptyList()

                if (incoming.isEmpty()) {
                    if (resetTrackerAfter) {
                        lastSyncedNativeLines = emptyList()
                    }
                    return@synchronized emptyList<String>()
                }

                val prev = lastSyncedNativeLines
                val overlap = findOverlapSuffixPrefix(prev, incoming)
                val delta = if (overlap < incoming.size) incoming.subList(overlap, incoming.size) else emptyList()
                lastSyncedNativeLines = if (resetTrackerAfter) emptyList() else incoming.takeLast(512)
                delta
            }

            if (newLines.isNotEmpty()) {
                val now = Date()
                val dateKey = currentDateKey(now)
                val ts = currentTimeString(now)
                for (line in newLines) {
                    val formatted = if (line.startsWith("[")) line else "[$ts][LIBRETRO] $line"
                    pendingDiskLines.add(dateKey to formatted)
                }
                flushPendingLogsToDisk()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed persisting native logs to daily file", e)
        }
    }

    private fun findOverlapSuffixPrefix(previous: List<String>, current: List<String>): Int {
        if (previous.isEmpty() || current.isEmpty()) return 0
        val maxOverlap = minOf(previous.size, current.size)
        for (len in maxOverlap downTo 1) {
            var matches = true
            val prevStart = previous.size - len
            for (i in 0 until len) {
                if (previous[prevStart + i] != current[i]) {
                    matches = false
                    break
                }
            }
            if (matches) return len
        }
        return 0
    }

    private fun persistLogLine(dateKey: String, line: String, forceImmediate: Boolean = false) {
        pendingDiskLines.add(dateKey to line)
        if (forceImmediate || pendingDiskLines.size >= 20) {
            flushPendingLogsToDisk()
        }
    }

    private fun drainPendingLinesToDiskInternal() {
        val groupedByDate = linkedMapOf<String, MutableList<String>>()
        while (true) {
            val item = pendingDiskLines.poll() ?: break
            groupedByDate.getOrPut(item.first) { mutableListOf() }.add(item.second)
        }
        if (groupedByDate.isEmpty()) return

        val logsDir = getLogsDirectory()
        for ((dateKey, lines) in groupedByDate) {
            try {
                val dailyFile = File(logsDir, "$dateKey.log")
                ensureDailyHeaderIfNew(dailyFile, dateKey)
                FileWriter(dailyFile, true).use { writer ->
                    for (line in lines) {
                        writer.appendLine(line)
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error writing daily log $dateKey.log", e)
            }
        }
    }

    fun flushPendingLogsToDisk() {
        if (isWriting.compareAndSet(false, true)) {
            fileExecutor.execute {
                try {
                    drainPendingLinesToDiskInternal()
                } catch (_: Exception) {
                } finally {
                    isWriting.set(false)
                    if (!pendingDiskLines.isEmpty()) {
                        flushPendingLogsToDisk()
                    }
                }
            }
        }
    }

    fun flushPendingLogsToDiskSync() {
        try {
            fileExecutor.submit {
                drainPendingLinesToDiskInternal()
            }.get(2, TimeUnit.SECONDS)
        } catch (e: Exception) {
            Log.w(TAG, "Sync log flush timed out or failed: ${e.message}")
        }
    }

    fun getLogQueue(): List<String> {
        return logQueue.toList()
    }

    fun getLastCrashReport(): String? = lastCrashReport

    fun getFullLogText(nativeLogs: String? = null): String {
        return try {
            val sb = StringBuilder()
            sb.appendLine("==========================================")
            sb.appendLine("🎮 RETROEMU DELUXE - TELEMETRY & CRASH LOGS")
            sb.appendLine("App Version: v${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})")
            sb.appendLine("Date: ${currentFullDateString()}")
            sb.appendLine("Device: ${Build.MANUFACTURER} ${Build.MODEL} (Android ${Build.VERSION.RELEASE}, API ${Build.VERSION.SDK_INT})")
            sb.appendLine("ABIs: ${Build.SUPPORTED_ABIS.joinToString(", ")}")
            sb.appendLine("Daily Log File: ${getLogsDirectoryDisplayPath()}/${getTodayLogFile().name}")
            sb.appendLine("==========================================")
            sb.appendLine()

            if (!lastCrashReport.isNullOrBlank()) {
                sb.appendLine("--- [⚠️ REPORTE DE CRASH DE LA SESIÓN PREVIA] ---")
                sb.appendLine(lastCrashReport!!.trim())
                sb.appendLine("-------------------------------------------------")
                sb.appendLine()
            }

            sb.appendLine("--- [FRONTEND & SYSTEM LOGS] ---")
            if (logQueue.isEmpty()) {
                sb.appendLine("(Pantalla limpia - el archivo diario sigue guardando todos los eventos)")
            } else {
                for (line in logQueue) {
                    sb.appendLine(line)
                }
            }
            sb.appendLine()
            sb.appendLine("--- [LIBRETRO CORE & NDK LOGS] ---")
            if (!nativeLogs.isNullOrBlank()) {
                sb.appendLine(nativeLogs.trim())
            } else {
                sb.appendLine("(No core logs recorded yet - waiting for ROM / Core activity)")
            }
            sb.appendLine("==========================================")
            sb.toString()
        } catch (e: Exception) {
            "Telemetry error: ${e.localizedMessage}"
        }
    }

    fun copyToClipboard(context: Context, nativeLogs: String? = null) {
        try {
            appendNativeLogsToDailyFile(nativeLogs)
            val fullText = getFullLogText(nativeLogs)
            val wasTrimmed = fullText.length > MAX_CLIPBOARD_CHARS
            val textToCopy = if (!wasTrimmed) {
                fullText
            } else {
                val headSize = 6000.coerceAtMost(fullText.length / 4)
                val notice = "\n\n... [⚠️ RECORTADO AL LÍMITE DEL PORTAPAPELES DE ANDROID (${fullText.length} chars) — EL LOG COMPLETO ESTÁ EN 'Hoy .log'] ...\n\n"
                val tailBudget = (MAX_CLIPBOARD_CHARS - headSize - notice.length).coerceAtLeast(32_000)
                fullText.take(headSize) + notice + fullText.takeLast(tailBudget)
            }
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            try {
                clipboard.setPrimaryClip(ClipData.newPlainText("RetroEMU Telemetry Logs", textToCopy))
            } catch (binderErr: Throwable) {
                val safeTail = "... [⚠️ RECORTADO POR BINDER IPC] ...\n" + fullText.takeLast(120_000)
                clipboard.setPrimaryClip(ClipData.newPlainText("RetroEMU Telemetry Logs", safeTail))
            }
            val toastMsg = if (wasTrimmed) {
                "Registros copiados (parte reciente; usa 'Hoy .log' para completo)"
            } else {
                "Registros copiados al portapapeles"
            }
            Toast.makeText(context, toastMsg, Toast.LENGTH_SHORT).show()
            log("LOGS", "Telemetry logs copied to clipboard (${textToCopy.length}/${fullText.length} chars)")
        } catch (e: Throwable) {
            logError("CLIPBOARD", "Failed to copy logs to clipboard", e)
            Toast.makeText(context, "Error al copiar registros", Toast.LENGTH_SHORT).show()
        }
    }

    /**
     * Shares a daily .log file directly as an attachment via FileProvider (Telegram, WhatsApp, Drive, Gmail, etc.).
     */
    fun shareDailyLogFile(context: Context, logFile: File? = null, nativeLogs: String? = null) {
        try {
            val todayFile = getTodayLogFile(context)
            val isToday = logFile == null || logFile.absolutePath == todayFile.absolutePath
            if (isToday) {
                appendNativeLogsToDailyFile(nativeLogs)
                flushPendingLogsToDiskSync()
                ensureDailyHeaderIfNew(todayFile, currentDateKey())
            }

            val sourceFile = logFile ?: todayFile
            if (!sourceFile.exists()) {
                Toast.makeText(context, "Archivo de log no encontrado", Toast.LENGTH_SHORT).show()
                return
            }

            val authority = "${context.packageName}.fileprovider"
            val shareUri = try {
                FileProvider.getUriForFile(context, authority, sourceFile)
            } catch (_: Exception) {
                // Fallback copy into internal filesDir/Logs (always exposed in file_paths.xml)
                val internalCopy = File(File(context.filesDir, "Logs").apply { mkdirs() }, sourceFile.name)
                if (internalCopy.absolutePath != sourceFile.absolutePath) {
                    sourceFile.copyTo(internalCopy, overwrite = true)
                }
                FileProvider.getUriForFile(context, authority, internalCopy)
            }

            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, "RetroEMU Log - ${sourceFile.name}")
                putExtra(Intent.EXTRA_STREAM, shareUri)
                clipData = ClipData.newRawUri(sourceFile.name, shareUri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }

            val chooser = Intent.createChooser(sendIntent, "Compartir ${sourceFile.name}")
            chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(chooser)
            log("SHARE", "Archivo diario compartido: ${sourceFile.name} (${sourceFile.length()} B)")
        } catch (e: Exception) {
            logError("SHARE", "Failed to share daily log file", e)
            Toast.makeText(context, "No se pudo compartir el archivo .log", Toast.LENGTH_SHORT).show()
        }
    }

    fun shareToTelegramOrApps(context: Context, nativeLogs: String? = null) {
        shareDailyLogFile(context = context, logFile = null, nativeLogs = nativeLogs)
    }

    fun clearLogs() {
        clear()
    }
}
