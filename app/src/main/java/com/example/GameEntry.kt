package com.example

import androidx.compose.runtime.Immutable

/**
 * Full EmulationStation gamelist.xml Game Entry model.
 */
@Immutable
data class GameEntry(
    val id: String = "",
    val path: String = "",
    val name: String = "",
    val desc: String = "",
    val image: String = "",
    val video: String = "",
    val marquee: String = "",
    val thumbnail: String = "",
    val fanart: String = "",
    val manual: String = "",
    val bezel: String = "",
    val rating: String = "",
    val releaseDate: String = "",
    val developer: String = "",
    val publisher: String = "",
    val genre: String = "",
    val players: String = "",
    val playCount: String = "",
    val lastPlayed: String = "",
    val favorite: String = "false",
    val crc32: String = "",
    val md5: String = "",
    val lang: String = "",
    val region: String = ""
) {
    val cleanName: String
        get() = name.ifBlank {
            val fileName = path.substringAfterLast('/').substringAfterLast('\\')
            fileName.substringBeforeLast('.')
        }

    val displayReleaseYear: String
        get() = if (releaseDate.length >= 4) releaseDate.take(4) else ""

    val numericRating: Float
        get() = rating.toFloatOrNull() ?: 0f

    val isFavorite: Boolean
        get() = favorite.equals("true", ignoreCase = true) || favorite == "1"
}
