package com.example

import android.net.Uri
import androidx.compose.runtime.Immutable

@Immutable
data class RomItem(
    val uri: Uri,
    val fileName: String,
    val internalTitle: String,
    val sizeBytes: Long,
    val isColor: Boolean = false,
    val extension: String,
    val systemTag: String = ""
)

fun RomItem.toFavoriteKey(): String {
    val sys = systemTag.lowercase().trim()
    return if (sys.isNotBlank()) "$sys/$fileName" else fileName
}

fun RomItem.isFavorite(favoriteSet: Set<String>): Boolean {
    val sys = systemTag.lowercase().trim()
    val keySlash = if (sys.isNotBlank()) "$sys/$fileName" else ""
    val keyColon = if (sys.isNotBlank()) "$sys:$fileName" else ""

    if (keySlash.isNotBlank() && favoriteSet.contains(keySlash)) return true
    if (keyColon.isNotBlank() && favoriteSet.contains(keyColon)) return true

    // Fallback for legacy favorites without system prefix:
    // Only match legacy bare fileName if NO scoped key exists for this file in another system
    if (favoriteSet.contains(fileName)) {
        val hasConflict = favoriteSet.any { entry ->
            (entry.contains('/') || entry.contains(':')) &&
            (entry.substringAfter('/').substringAfter(':') == fileName) &&
            !entry.startsWith("$sys/") && !entry.startsWith("$sys:")
        }
        return !hasConflict
    }
    return false
}
