package com.example.media

import android.net.Uri
import com.example.data.model.BexMediaItem
import com.example.data.model.MediaKind
import com.example.data.model.TimedLyricLine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale

object LrcLyricsRepository {
    suspend fun search(title: String, artist: String, durationMs: Long): Result<List<TimedLyricLine>> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanTitle = title.trim().ifBlank { error("Track title is missing") }
            val query = buildString {
                append("track_name=").append(URLEncoder.encode(cleanTitle, "UTF-8"))
                if (artist.isNotBlank()) append("&artist_name=").append(URLEncoder.encode(artist, "UTF-8"))
                if (durationMs > 0L) append("&duration=").append(durationMs / 1000L)
            }
            val connection = (URL("https://lrclib.net/api/search?$query").openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 9000
                readTimeout = 9000
                setRequestProperty("User-Agent", "BexMediaPlayer/1.0")
                setRequestProperty("Accept", "application/json")
            }
            try {
                if (connection.responseCode !in 200..299) error("Lyrics service returned HTTP ${connection.responseCode}")
                val body = connection.inputStream.bufferedReader().use { it.readText() }
                val results = JSONArray(body)
                var chosen: String? = null
                for (i in 0 until results.length()) {
                    val item = results.optJSONObject(i) ?: continue
                    val synced = item.optString("syncedLyrics").takeIf { it.isNotBlank() && it != "null" }
                    if (synced != null) { chosen = synced; break }
                }
                parseLrc(chosen ?: error("No synchronized lyrics found for this track"))
            } finally {
                connection.disconnect()
            }
        }
    }

    fun parseLrc(content: String): List<TimedLyricLine> {
        val pattern = Regex("""\[(\d{1,2}):(\d{2})(?:\.(\d{1,3}))?\](.*)""")
        return content.lineSequence().flatMap { line ->
            val match = pattern.find(line.trim()) ?: return@flatMap emptySequence()
            val minutes = match.groupValues[1].toLong()
            val seconds = match.groupValues[2].toLong()
            val fraction = match.groupValues[3].padEnd(3, '0').take(3).toLongOrNull() ?: 0L
            val text = match.groupValues[4].trim()
            if (text.isBlank()) emptySequence() else sequenceOf(TimedLyricLine((minutes * 60 + seconds) * 1000 + fraction, text))
        }.sortedBy { it.startMs }.toList()
    }
}

object M3uPlaylistCodec {
    fun parse(content: String): List<BexMediaItem> {
        var pendingTitle: String? = null
        return content.lineSequence().map { it.trim() }.filter { it.isNotBlank() && !it.startsWith("#EXTM3U", true) }
            .mapNotNull { line ->
                if (line.startsWith("#EXTINF:", true)) {
                    pendingTitle = line.substringAfter(',').trim().takeIf { it.isNotBlank() }
                    null
                } else if (line.startsWith("#")) null else {
                    val uri = when {
                        line.startsWith("http://", true) || line.startsWith("https://", true) ||
                            line.startsWith("content://", true) || line.startsWith("file://", true) -> line
                        else -> Uri.fromFile(File(line)).toString()
                    }
                    val name = pendingTitle ?: line.substringAfterLast('/').substringAfterLast('\\').substringBefore('?')
                    pendingTitle = null
                    val lower = line.substringBefore('?').lowercase(Locale.ROOT)
                    val kind = when {
                        lower.endsWith(".mp3") || lower.endsWith(".m4a") || lower.endsWith(".flac") ||
                            lower.endsWith(".wav") || lower.endsWith(".ogg") || lower.endsWith(".aac") -> MediaKind.AUDIO
                        lower.endsWith(".m3u8") || lower.endsWith(".mpd") -> MediaKind.STREAM
                        else -> MediaKind.VIDEO
                    }
                    BexMediaItem(uri = uri, title = name.ifBlank { "Playlist item" }, subtitle = "Imported M3U playlist", kind = kind, isRemoteStream = uri.startsWith("http"))
                }
            }.toList()
    }

    fun export(items: List<BexMediaItem>): String = buildString {
        appendLine("#EXTM3U")
        items.forEach { item ->
            val durationSeconds = if (item.durationMs > 0L) (item.durationMs / 1000L).toInt() else -1
            appendLine("#EXTINF:$durationSeconds,${item.title.replace('\n', ' ')}")
            appendLine(item.uri)
        }
    }
}
