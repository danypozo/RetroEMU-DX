package com.example

import android.util.Log
import android.util.Xml
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.xmlpull.v1.XmlPullParser
import java.io.File
import java.io.InputStream

/**
 * Ultra-fast XmlPullParser implementation for reading EmulationStation gamelist.xml.
 * Executes on Dispatchers.IO to guarantee 0 main-thread I/O stalls on app startup.
 */
object GamelistXmlParser {

    suspend fun parse(file: File): List<GameEntry> = withContext(Dispatchers.IO) {
        if (!file.exists() || !file.canRead()) return@withContext emptyList()
        try {
            file.inputStream().use { inputStream ->
                parse(inputStream)
            }
        } catch (e: Exception) {
            Log.e("GamelistXmlParser", "Error reading gamelist.xml file: ${file.absolutePath}", e)
            emptyList()
        }
    }

    suspend fun parse(inputStream: InputStream): List<GameEntry> = withContext(Dispatchers.IO) {
        val games = mutableListOf<GameEntry>()
        try {
            val parser = Xml.newPullParser()
            parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
            parser.setInput(inputStream, "UTF-8")

            var eventType = parser.eventType
            var currentTag: String? = null
            var currentGameBuilder = MutableGameEntry()
            var hasValidSignature = false

            while (eventType != XmlPullParser.END_DOCUMENT) {
                when (eventType) {
                    XmlPullParser.START_TAG -> {
                        val tagName = parser.name?.lowercase()
                        if (tagName == "gamelist") {
                            hasValidSignature = true
                        } else if (tagName == "game") {
                            currentGameBuilder = MutableGameEntry()
                            val attrId = parser.getAttributeValue(null, "id")
                            if (!attrId.isNullOrBlank()) {
                                currentGameBuilder.id = attrId
                            }
                        }
                        currentTag = tagName
                    }
                    XmlPullParser.TEXT -> {
                        val text = parser.text?.trim() ?: ""
                        if (text.isNotEmpty() && currentTag != null) {
                            currentGameBuilder.setField(currentTag, text)
                        }
                    }
                    XmlPullParser.END_TAG -> {
                        val tagName = parser.name?.lowercase()
                        if (tagName == "game") {
                            games.add(currentGameBuilder.toGameEntry())
                        }
                        currentTag = null
                    }
                }
                eventType = parser.next()
            }
        } catch (e: Exception) {
            Log.e("GamelistXmlParser", "Failed to parse EmulationStation gamelist XML", e)
        }
        games
    }

    private class MutableGameEntry {
        var id: String = ""
        var path: String = ""
        var name: String = ""
        var desc: String = ""
        var image: String = ""
        var video: String = ""
        var marquee: String = ""
        var thumbnail: String = ""
        var fanart: String = ""
        var manual: String = ""
        var bezel: String = ""
        var rating: String = ""
        var releaseDate: String = ""
        var developer: String = ""
        var publisher: String = ""
        var genre: String = ""
        var players: String = ""
        var playCount: String = ""
        var lastPlayed: String = ""
        var favorite: String = "false"
        var crc32: String = ""
        var md5: String = ""
        var lang: String = ""
        var region: String = ""

        fun setField(tag: String, text: String) {
            when (tag) {
                "id" -> if (id.isEmpty()) id = text
                "path" -> path = if (path.isEmpty()) text else "$path $text"
                "name" -> name = if (name.isEmpty()) text else "$name $text"
                "desc" -> desc = if (desc.isEmpty()) text else "$desc $text"
                "image" -> image = text
                "video" -> video = text
                "marquee", "wheel" -> marquee = text
                "thumbnail" -> thumbnail = text
                "fanart" -> fanart = text
                "manual" -> manual = text
                "bezel" -> bezel = text
                "rating" -> rating = text
                "releasedate" -> releaseDate = text
                "developer" -> developer = if (developer.isEmpty()) text else "$developer $text"
                "publisher" -> publisher = if (publisher.isEmpty()) text else "$publisher $text"
                "genre" -> genre = if (genre.isEmpty()) text else "$genre $text"
                "players" -> players = text
                "playcount" -> playCount = text
                "lastplayed" -> lastPlayed = text
                "favorite" -> favorite = text
                "crc32" -> crc32 = text
                "md5" -> md5 = text
                "lang" -> lang = text
                "region" -> region = text
            }
        }

        fun toGameEntry(): GameEntry {
            return GameEntry(
                id = id,
                path = path,
                name = name,
                desc = desc,
                image = image,
                video = video,
                marquee = marquee,
                thumbnail = thumbnail,
                fanart = fanart,
                manual = manual,
                bezel = bezel,
                rating = rating,
                releaseDate = releaseDate,
                developer = developer,
                publisher = publisher,
                genre = genre,
                players = players,
                playCount = playCount,
                lastPlayed = lastPlayed,
                favorite = favorite,
                crc32 = crc32,
                md5 = md5,
                lang = lang,
                region = region
            )
        }
    }
}
