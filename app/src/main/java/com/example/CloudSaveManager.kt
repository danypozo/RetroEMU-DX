package com.example

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

data class CloudSyncReport(
    val success: Boolean = false,
    val totalSavesCount: Int = 0,
    val archiveSizeBytes: Long = 0L,
    val message: String = ""
)

object CloudSaveManager {

    private val validSaveExtensions = setOf(
        "srm", "sav", "state", "state0", "state1", "state2", "state3", "state4",
        "state5", "state6", "state7", "state8", "state9", "png", "rtc",
        "mcr", "mcd", "gci", "dsv", "eep", "sra", "fla", "mpk",
        "brm", "nv", "bin", "raw", "dat", "vmu", "bcr", "bup"
    )

    suspend fun createSavesArchive(context: Context): File? = withContext(Dispatchers.IO) {
        try {
            val savesZip = File(context.cacheDir, "retroemu_saves_backup.zip")
            if (savesZip.exists()) savesZip.delete()

            val baseDirs = listOfNotNull(
                context.getExternalFilesDir(null),
                context.filesDir
            ).distinctBy { it.canonicalPath }

            val saveDirsToPack = mutableListOf<File>()
            for (b in baseDirs) {
                saveDirsToPack.add(File(b, "saves"))
                saveDirsToPack.add(File(b, "savestates"))
            }

            var packedCount = 0
            val packedEntryNames = mutableSetOf<String>()

            ZipOutputStream(FileOutputStream(savesZip)).use { zos ->
                for (dir in saveDirsToPack.distinctBy { it.canonicalPath }) {
                    if (!dir.exists() || !dir.isDirectory) continue
                    val rootBase = dir.parentFile ?: continue
                    val files = dir.walkTopDown().filter { it.isFile }.toList()
                    for (f in files) {
                        val ext = f.extension.lowercase()
                        if (ext in validSaveExtensions && f.length() > 0) {
                            val relPath = f.relativeTo(rootBase).path.replace('\\', '/')
                            if (packedEntryNames.add(relPath)) {
                                val entry = ZipEntry(relPath)
                                zos.putNextEntry(entry)
                                FileInputStream(f).use { fis -> fis.copyTo(zos) }
                                zos.closeEntry()
                                packedCount++
                            }
                        }
                    }
                }
            }

            if (packedCount > 0 && savesZip.exists() && savesZip.length() > 50L) {
                TelemetryLogger.log("CLOUDSAVE", "✓ Creado archivo comprimido de partidas guardadas: $packedCount archivos (${savesZip.length()} bytes)")
                savesZip
            } else {
                null
            }
        } catch (e: Exception) {
            TelemetryLogger.logError("CLOUDSAVE", "Error creando archivo comprimido de partidas", e)
            null
        }
    }

    suspend fun restoreSavesFromArchive(context: Context, zipFile: File): CloudSyncReport = withContext(Dispatchers.IO) {
        try {
            if (!zipFile.exists() || zipFile.length() < 50L) {
                return@withContext CloudSyncReport(false, 0, 0, "Archivo de respaldo no encontrado o corrupto")
            }

            var restoredCount = 0
            val targetBaseDir = context.getExternalFilesDir(null) ?: context.filesDir
            val canonicalTargetBase = targetBaseDir.canonicalPath

            ZipInputStream(FileInputStream(zipFile)).use { zis ->
                var entry: ZipEntry? = zis.nextEntry
                while (entry != null) {
                    if (!entry.isDirectory) {
                        val rawName = entry.name.replace('\\', '/').trimStart('/')
                        val normalizedName = when {
                            rawName.contains("saves/") -> "saves/" + rawName.substringAfter("saves/")
                            rawName.contains("savestates/") -> "savestates/" + rawName.substringAfter("savestates/")
                            else -> rawName
                        }
                        val fileName = File(normalizedName).name
                        val ext = File(fileName).extension.lowercase()

                        if (ext in validSaveExtensions) {
                            val destFile = File(targetBaseDir, normalizedName)
                            if (destFile.canonicalPath.startsWith(canonicalTargetBase + File.separator)) {
                                destFile.parentFile?.mkdirs()
                                FileOutputStream(destFile).use { fos -> zis.copyTo(fos) }
                                restoredCount++
                            }
                        }
                    }
                    entry = zis.nextEntry
                }
            }

            TelemetryLogger.log("CLOUDSAVE", "✓ Restauradas $restoredCount partidas guardadas desde archivo de respaldo")
            CloudSyncReport(true, restoredCount, zipFile.length(), "Se restauraron $restoredCount partidas con éxito")
        } catch (e: Exception) {
            TelemetryLogger.logError("CLOUDSAVE", "Error restaurando partidas guardadas", e)
            CloudSyncReport(false, 0, 0, "Error de restauración: ${e.message}")
        }
    }

    suspend fun exportSavesToUri(context: Context, destUri: Uri): CloudSyncReport = withContext(Dispatchers.IO) {
        val archive = createSavesArchive(context)
            ?: return@withContext CloudSyncReport(false, 0, 0, "No se encontraron partidas guardadas para respaldar")

        try {
            context.contentResolver.openOutputStream(destUri)?.use { out ->
                FileInputStream(archive).use { input -> input.copyTo(out) }
            }
            CloudSyncReport(true, 1, archive.length(), "Respaldo exportado con éxito")
        } catch (e: Exception) {
            CloudSyncReport(false, 0, 0, "Error exportando respaldo: ${e.message}")
        }
    }

    suspend fun importSavesFromUri(context: Context, srcUri: Uri): CloudSyncReport = withContext(Dispatchers.IO) {
        try {
            val tempZip = File(context.cacheDir, "temp_import_saves.zip")
            if (tempZip.exists()) tempZip.delete()

            context.contentResolver.openInputStream(srcUri)?.use { input ->
                FileOutputStream(tempZip).use { output -> input.copyTo(output) }
            }

            val result = restoreSavesFromArchive(context, tempZip)
            try { if (tempZip.exists()) tempZip.delete() } catch (_: Exception) {}
            result
        } catch (e: Exception) {
            CloudSyncReport(false, 0, 0, "Error al importar respaldo: ${e.message}")
        }
    }
}
