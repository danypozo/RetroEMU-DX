package com.example

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import java.io.File

/**
 * Servicio en primer plano que ejecuta conversiones/compresiones de ROMs (CHD v5, CSO, ZIP, M3U)
 * en segundo plano mostrando una barra de progreso en la notificación del sistema.
 * El botón "Cancelar" de la notificación abre la app en el diálogo de confirmación para evitar
 * cancelaciones accidentales.
 */
class RomConversionService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var activeJob: Job? = null
    private var wakeLock: PowerManager.WakeLock? = null
    private var lastNotifyMs = 0L

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        ensureChannel(this)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_START_PENDING_BATCH) {
            val payload = pendingBatch
            pendingBatch = null
            if (payload != null && activeJob?.isActive != true) {
                startForegroundWithNotification(
                    title = payload.title,
                    content = "Preparando ${payload.totalItems} archivo(s)...",
                    progress = 0,
                    indeterminate = true
                )
                acquireWakeLock()
                activeJob = serviceScope.launch {
                    try {
                        runBatch(payload)
                    } finally {
                        releaseWakeLock()
                        stopForegroundCompat()
                        stopSelf(startId)
                    }
                }
            } else if (activeJob?.isActive != true) {
                stopSelf(startId)
            }
        }
        return START_NOT_STICKY
    }

    private fun runBatch(payload: PendingConversionBatch) {
        val total = payload.totalItems
        RomConversionStateHolder.beginJob(
            jobTitle = payload.title,
            formatBadge = payload.badge,
            totalFiles = total,
            deleteOriginal = payload.deleteOriginalAfterVerify,
            zipLevel = payload.zipLevel
        )

        var okCount = 0
        var failCount = 0
        var deletedCount = 0
        var lastIndex = 0

        if (payload.m3uGroups.isNotEmpty()) {
            for (group in payload.m3uGroups) {
                if (RomConversionStateHolder.cancelRequested) break
                lastIndex++
                RomConversionStateHolder.updateFileProgress(lastIndex, total, group.outputM3uFile.name, 0.2f)
                updateProgressNotification(
                    title = "${payload.badge} ($lastIndex/$total)",
                    content = group.outputM3uFile.name,
                    overallPct = (((lastIndex - 1) * 100) / total.coerceAtLeast(1))
                )
                val res = M3uAndChdEngine.generateM3uPlaylist(group)
                RomConversionStateHolder.recordFileResult(res)
                if (res.success) okCount++ else failCount++
                RomConversionStateHolder.updateFileProgress(lastIndex, total, group.outputM3uFile.name, 1f)
            }
        }

        for (candidate in payload.candidates) {
            if (RomConversionStateHolder.cancelRequested) break
            lastIndex++
            val targetName = candidate.outputFileName.ifBlank {
                when (candidate.targetFormat) {
                    ConversionTargetFormat.CHD -> "${candidate.sourceFile.nameWithoutExtension}.chd"
                    ConversionTargetFormat.RVZ -> "${candidate.sourceFile.nameWithoutExtension}.rvz"
                    ConversionTargetFormat.CSO_COMPRESS -> "${candidate.sourceFile.nameWithoutExtension}.cso"
                    ConversionTargetFormat.CSO_DECOMPRESS -> "${candidate.sourceFile.nameWithoutExtension}.iso"
                    ConversionTargetFormat.ZIP_COMPRESS -> "${candidate.sourceFile.nameWithoutExtension}.zip"
                    ConversionTargetFormat.ZIP_EXTRACT -> candidate.sourceFile.nameWithoutExtension
                    ConversionTargetFormat.M3U_GENERATE -> "${candidate.sourceFile.nameWithoutExtension}.m3u"
                }
            }
            val parent = candidate.sourceFile.parentFile ?: continue
            val outputFile = File(parent, targetName)

            val progressCallback: (Float) -> Unit = { p ->
                RomConversionStateHolder.updateFileProgress(
                    fileIndex = lastIndex,
                    totalFiles = total,
                    fileName = candidate.sourceFile.name,
                    fileProgress = p
                )
                val now = System.currentTimeMillis()
                if (now - lastNotifyMs >= 250L || p >= 0.99f) {
                    lastNotifyMs = now
                    val st = RomConversionStateHolder.state.value
                    val pct = (st.overallProgress * 100f).toInt().coerceIn(0, 100)
                    val savedTxt = if (st.bytesSavedSoFar > 0L) " · -${formatRomBytes(st.bytesSavedSoFar)}" else ""
                    updateProgressNotification(
                        title = "${payload.badge} $pct% ($lastIndex/$total)",
                        content = "${candidate.sourceFile.name}$savedTxt",
                        overallPct = pct
                    )
                }
            }

            val rawResult = when (candidate.targetFormat) {
                ConversionTargetFormat.CHD -> M3uAndChdEngine.convertToChdV5(
                    sourceFile = candidate.sourceFile,
                    outputChdFile = outputFile,
                    compressionLevel = payload.zipLevel,
                    isCancelled = { RomConversionStateHolder.cancelRequested },
                    onProgress = progressCallback
                )
                ConversionTargetFormat.RVZ -> {
                    val rvzRes = RvzAndWbfsEngine.convertToRvzV1(
                        sourceFile = candidate.sourceFile,
                        destRvzFile = outputFile,
                        systemId = candidate.systemId,
                        compressionLevel = payload.zipLevel,
                        isCancelled = { RomConversionStateHolder.cancelRequested },
                        onProgress = progressCallback
                    )
                    RomConversionFileResult(
                        sourceName = candidate.sourceFile.name,
                        outputName = outputFile.name,
                        originalBytes = candidate.sizeBytes,
                        outputBytes = rvzRes.outputBytes,
                        verified = rvzRes.verified,
                        success = rvzRes.success,
                        message = rvzRes.message
                    )
                }
                ConversionTargetFormat.CSO_COMPRESS -> RomZipAndCsoEngine.compressIsoToCso(
                    isoFile = candidate.sourceFile,
                    outputCsoFile = outputFile,
                    compressionLevel = payload.zipLevel,
                    isCancelled = { RomConversionStateHolder.cancelRequested },
                    onProgress = progressCallback
                )
                ConversionTargetFormat.CSO_DECOMPRESS -> RomZipAndCsoEngine.decompressCsoToIso(
                    csoFile = candidate.sourceFile,
                    outputIsoFile = outputFile,
                    isCancelled = { RomConversionStateHolder.cancelRequested },
                    onProgress = progressCallback
                )
                ConversionTargetFormat.ZIP_COMPRESS -> RomZipAndCsoEngine.compressFilesToZip(
                    sourceFiles = listOf(candidate.sourceFile),
                    outputZipFile = outputFile,
                    compressionLevel = payload.zipLevel,
                    isCancelled = { RomConversionStateHolder.cancelRequested },
                    onProgress = progressCallback
                )
                ConversionTargetFormat.ZIP_EXTRACT -> RomZipAndCsoEngine.extractZip(
                    zipFile = candidate.sourceFile,
                    destDir = parent,
                    isCancelled = { RomConversionStateHolder.cancelRequested },
                    onProgress = progressCallback
                )
                ConversionTargetFormat.M3U_GENERATE -> RomConversionFileResult(
                    candidate.sourceFile.name, "", candidate.sizeBytes, 0L, false, false, "Usa el generador M3U."
                )
            }

            val wasCancelled = RomConversionStateHolder.cancelRequested
            var didDelete = false
            if (!wasCancelled && rawResult.success && rawResult.verified && payload.deleteOriginalAfterVerify) {
                val filesToDelete = buildList {
                    add(candidate.sourceFile)
                    addAll(candidate.extraFiles)
                }.distinctBy { runCatching { it.canonicalPath }.getOrDefault(it.absolutePath) }
                var allDeleted = true
                for (f in filesToDelete) {
                    if (f.exists() && f != outputFile) {
                        if (!f.delete()) allDeleted = false
                    }
                }
                if (allDeleted && filesToDelete.isNotEmpty()) {
                    didDelete = true
                    deletedCount++
                }
            }

            val finalResult = rawResult.copy(deletedOriginal = didDelete)
            RomConversionStateHolder.recordFileResult(finalResult)
            if (wasCancelled) break
            if (finalResult.success) okCount++ else failCount++
        }

        val st = RomConversionStateHolder.state.value
        val savedStr = formatRomBytes(st.bytesSavedSoFar)
        if (RomConversionStateHolder.cancelRequested) {
            val summary = "Conversión cancelada ($okCount completados antes de detener)."
            RomConversionStateHolder.finishJob(ConversionStatus.CANCELLED, summary)
            showFinishNotification("Conversión cancelada", summary)
        } else if (okCount == 0 && failCount > 0) {
            val firstErr = st.results.firstOrNull { !it.success }?.message ?: "Error al procesar los archivos."
            RomConversionStateHolder.finishJob(ConversionStatus.FAILED, "No se pudo convertir ningún archivo.", firstErr)
            showFinishNotification("Error en la conversión", firstErr)
        } else {
            val deletedSuffix = if (deletedCount > 0) " · $deletedCount original(es) borrados" else ""
            val failSuffix = if (failCount > 0) " · $failCount con error" else ""
            val summary = "Listo: $okCount/$total convertidos · Ahorro: $savedStr$deletedSuffix$failSuffix"
            RomConversionStateHolder.finishJob(ConversionStatus.COMPLETED, summary)
            showFinishNotification("Conversión completada", summary)
        }
    }

    private fun startForegroundWithNotification(title: String, content: String, progress: Int, indeterminate: Boolean) {
        val notif = buildProgressNotification(title, content, progress, indeterminate)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(NOTIF_ID_PROGRESS, notif, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
        } else {
            startForeground(NOTIF_ID_PROGRESS, notif)
        }
    }

    private fun updateProgressNotification(title: String, content: String, overallPct: Int) {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(NOTIF_ID_PROGRESS, buildProgressNotification(title, content, overallPct, indeterminate = false))
    }

    private fun showFinishNotification(title: String, content: String) {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val openIntent = PendingIntent.getActivity(
            this,
            101,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notif = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_sys_download_done)
            .setContentTitle(title)
            .setContentText(content)
            .setStyle(NotificationCompat.BigTextStyle().bigText(content))
            .setAutoCancel(true)
            .setContentIntent(openIntent)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()
        nm.notify(NOTIF_ID_FINISH, notif)
    }

    private fun buildProgressNotification(
        title: String,
        content: String,
        progress: Int,
        indeterminate: Boolean
    ): Notification {
        val openAppIntent = PendingIntent.getActivity(
            this,
            100,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        // Opens the app with the cancel confirmation dialog pre-shown (never cancels accidentally!)
        val cancelConfirmIntent = PendingIntent.getActivity(
            this,
            102,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(EXTRA_OPEN_CANCEL_DIALOG, true)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_sys_download)
            .setContentTitle(title)
            .setContentText(content)
            .setProgress(100, progress.coerceIn(0, 100), indeterminate)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(openAppIntent)
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, "Cancelar", cancelConfirmIntent)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    private fun stopForegroundCompat() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            stopForeground(STOP_FOREGROUND_REMOVE)
        } else {
            @Suppress("DEPRECATION")
            stopForeground(true)
        }
    }

    private fun acquireWakeLock() {
        runCatching {
            val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
            wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "RetroEMU:RomConverter").apply {
                acquire(60 * 60 * 1000L) // 1 hour safety cap
            }
        }
    }

    private fun releaseWakeLock() {
        runCatching {
            if (wakeLock?.isHeld == true) wakeLock?.release()
        }
        wakeLock = null
    }

    override fun onDestroy() {
        releaseWakeLock()
        serviceScope.cancel()
        super.onDestroy()
    }

    data class PendingConversionBatch(
        val title: String,
        val badge: String,
        val candidates: List<RomConversionCandidate> = emptyList(),
        val m3uGroups: List<MultiDiscGroup> = emptyList(),
        val deleteOriginalAfterVerify: Boolean = false,
        val zipLevel: Int = 6
    ) {
        val totalItems: Int get() = candidates.size + m3uGroups.size
    }

    companion object {
        const val CHANNEL_ID = "rom_converter_channel"
        const val ACTION_START_PENDING_BATCH = "com.example.action.START_ROM_CONVERSION"
        const val EXTRA_OPEN_CANCEL_DIALOG = "open_rom_conversion_cancel_dialog"
        private const val NOTIF_ID_PROGRESS = 4201
        private const val NOTIF_ID_FINISH = 4202

        @Volatile
        private var pendingBatch: PendingConversionBatch? = null

        fun ensureChannel(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                if (nm.getNotificationChannel(CHANNEL_ID) == null) {
                    val channel = NotificationChannel(
                        CHANNEL_ID,
                        "Conversor de ROMs",
                        NotificationManager.IMPORTANCE_LOW
                    ).apply {
                        description = "Muestra el progreso de conversión y compresión de ROMs en segundo plano."
                        setShowBadge(false)
                    }
                    nm.createNotificationChannel(channel)
                }
            }
        }

        fun startConversionBatch(
            context: Context,
            title: String,
            badge: String,
            candidates: List<RomConversionCandidate> = emptyList(),
            m3uGroups: List<MultiDiscGroup> = emptyList(),
            deleteOriginalAfterVerify: Boolean = false,
            zipLevel: Int = 6
        ): Boolean {
            if (candidates.isEmpty() && m3uGroups.isEmpty()) return false
            if (RomConversionStateHolder.state.value.isActive) return false
            ensureChannel(context)
            pendingBatch = PendingConversionBatch(
                title = title,
                badge = badge,
                candidates = candidates,
                m3uGroups = m3uGroups,
                deleteOriginalAfterVerify = deleteOriginalAfterVerify,
                zipLevel = zipLevel
            )
            val intent = Intent(context, RomConversionService::class.java).apply {
                action = ACTION_START_PENDING_BATCH
            }
            ContextCompat.startForegroundService(context, intent)
            return true
        }
    }
}
