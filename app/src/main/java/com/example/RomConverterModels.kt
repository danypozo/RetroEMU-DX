package com.example

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.io.File
import java.util.Locale

enum class ConversionTargetFormat(val badge: String, val label: String) {
    CHD("CHD", "CHD v5 (CD/DVD)"),
    RVZ("RVZ", "RVZ v1 (GC/Wii)"),
    CSO_COMPRESS("CSO", "CSO (PSP)"),
    CSO_DECOMPRESS("ISO", "CSO → ISO"),
    ZIP_COMPRESS("ZIP", "ZIP (Comprimir)"),
    ZIP_EXTRACT("UNZIP", "ZIP (Extraer)"),
    M3U_GENERATE("M3U", "Lista M3U (Multidisco)")
}

enum class ConversionStatus {
    IDLE,
    RUNNING,
    CANCELLING,
    COMPLETED,
    CANCELLED,
    FAILED
}

data class RomConversionCandidate(
    val id: String,
    val sourceFile: File,
    val systemId: String,
    val systemDisplayName: String,
    val systemEmoji: String,
    val sizeBytes: Long,
    val targetFormat: ConversionTargetFormat,
    val extraFiles: List<File> = emptyList(),
    val description: String = "",
    val outputFileName: String = ""
)

data class RomConversionFileResult(
    val sourceName: String,
    val outputName: String,
    val originalBytes: Long,
    val outputBytes: Long,
    val verified: Boolean,
    val success: Boolean,
    val message: String,
    val deletedOriginal: Boolean = false
) {
    val savedBytes: Long get() = (originalBytes - outputBytes).coerceAtLeast(0L)
}

data class MultiDiscGroup(
    val systemId: String,
    val systemDisplayName: String,
    val baseTitle: String,
    val directory: File,
    val discFiles: List<File>,
    val outputM3uFile: File,
    val alreadyExists: Boolean
)

data class RomConversionUiState(
    val status: ConversionStatus = ConversionStatus.IDLE,
    val jobTitle: String = "",
    val formatBadge: String = "",
    val currentFileName: String = "",
    val currentFileIndex: Int = 0,
    val totalFiles: Int = 0,
    val fileProgress: Float = 0f,
    val overallProgress: Float = 0f,
    val bytesSavedSoFar: Long = 0L,
    val originalTotalBytes: Long = 0L,
    val outputTotalBytes: Long = 0L,
    val isOverlayHidden: Boolean = false,
    val showCancelConfirmDialog: Boolean = false,
    val deleteOriginalAfterVerify: Boolean = false,
    val zipLevel: Int = 6,
    val summaryMessage: String = "",
    val errorMessage: String = "",
    val results: List<RomConversionFileResult> = emptyList(),
    val completionToken: Long = 0L
) {
    val isActive: Boolean
        get() = status == ConversionStatus.RUNNING || status == ConversionStatus.CANCELLING

    val hasVisibleOverlay: Boolean
        get() = status != ConversionStatus.IDLE
}

/**
 * Estado compartido en memoria entre RomConversionService (foreground + notificación),
 * FloatingRomConversionOverlay (ventana flotante ocultable en MainActivity) y RomConverterSubTab.
 */
object RomConversionStateHolder {
    private val _state = MutableStateFlow(RomConversionUiState())
    val state: StateFlow<RomConversionUiState> = _state.asStateFlow()

    @Volatile
    var cancelRequested: Boolean = false
        private set

    fun beginJob(
        jobTitle: String,
        formatBadge: String,
        totalFiles: Int,
        deleteOriginal: Boolean,
        zipLevel: Int
    ) {
        cancelRequested = false
        _state.update {
            RomConversionUiState(
                status = ConversionStatus.RUNNING,
                jobTitle = jobTitle,
                formatBadge = formatBadge,
                currentFileName = "Preparando...",
                currentFileIndex = 0,
                totalFiles = totalFiles,
                fileProgress = 0f,
                overallProgress = 0f,
                bytesSavedSoFar = 0L,
                originalTotalBytes = 0L,
                outputTotalBytes = 0L,
                isOverlayHidden = false,
                showCancelConfirmDialog = false,
                deleteOriginalAfterVerify = deleteOriginal,
                zipLevel = zipLevel,
                summaryMessage = "",
                errorMessage = "",
                results = emptyList(),
                completionToken = it.completionToken
            )
        }
    }

    fun updateFileProgress(
        fileIndex: Int,
        totalFiles: Int,
        fileName: String,
        fileProgress: Float,
        bytesSavedSoFar: Long = _state.value.bytesSavedSoFar
    ) {
        val clampedFile = fileProgress.coerceIn(0f, 1f)
        val overall = if (totalFiles > 0) {
            (((fileIndex - 1).coerceAtLeast(0) + clampedFile) / totalFiles.toFloat()).coerceIn(0f, 1f)
        } else 0f
        _state.update {
            it.copy(
                currentFileIndex = fileIndex,
                totalFiles = totalFiles,
                currentFileName = fileName,
                fileProgress = clampedFile,
                overallProgress = overall,
                bytesSavedSoFar = bytesSavedSoFar
            )
        }
    }

    fun recordFileResult(result: RomConversionFileResult) {
        _state.update { cur ->
            val newOrig = cur.originalTotalBytes + result.originalBytes
            val newOut = cur.outputTotalBytes + if (result.success) result.outputBytes else result.originalBytes
            val newSaved = (newOrig - newOut).coerceAtLeast(0L)
            cur.copy(
                originalTotalBytes = newOrig,
                outputTotalBytes = newOut,
                bytesSavedSoFar = newSaved,
                results = cur.results + result
            )
        }
    }

    fun finishJob(
        status: ConversionStatus,
        summaryMessage: String,
        errorMessage: String = ""
    ) {
        _state.update {
            it.copy(
                status = status,
                fileProgress = if (status == ConversionStatus.COMPLETED) 1f else it.fileProgress,
                overallProgress = if (status == ConversionStatus.COMPLETED) 1f else it.overallProgress,
                showCancelConfirmDialog = false,
                isOverlayHidden = false,
                summaryMessage = summaryMessage,
                errorMessage = errorMessage,
                completionToken = System.currentTimeMillis()
            )
        }
    }

    fun setOverlayHidden(hidden: Boolean) {
        _state.update { it.copy(isOverlayHidden = hidden) }
    }

    fun requestCancelConfirmation() {
        if (_state.value.isActive) {
            _state.update { it.copy(showCancelConfirmDialog = true, isOverlayHidden = false) }
        }
    }

    fun dismissCancelConfirmation() {
        _state.update { it.copy(showCancelConfirmDialog = false) }
    }

    fun confirmCancel() {
        cancelRequested = true
        _state.update {
            it.copy(
                status = if (it.isActive) ConversionStatus.CANCELLING else it.status,
                showCancelConfirmDialog = false,
                currentFileName = "Cancelando y limpiando archivos temporales..."
            )
        }
    }

    fun dismissOverlay() {
        if (!_state.value.isActive) {
            _state.update { it.copy(status = ConversionStatus.IDLE, results = emptyList(), summaryMessage = "", errorMessage = "") }
        } else {
            _state.update { it.copy(isOverlayHidden = true) }
        }
    }

    fun resetForTests() {
        cancelRequested = false
        _state.value = RomConversionUiState()
    }
}

fun formatRomBytes(bytes: Long): String {
    if (bytes <= 0L) return "0 B"
    val kb = bytes / 1024.0
    if (kb < 1024.0) return String.format(Locale.getDefault(), "%.1f KB", kb)
    val mb = kb / 1024.0
    if (mb < 1024.0) return String.format(Locale.getDefault(), "%.1f MB", mb)
    val gb = mb / 1024.0
    return String.format(Locale.getDefault(), "%.2f GB", gb)
}
