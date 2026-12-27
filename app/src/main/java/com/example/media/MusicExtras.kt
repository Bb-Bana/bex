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
        val timestampPattern = Regex("""\[(\d{1,2}):(\d{2})(?:\.(\d{1,3}))?\]""")
        val parsed = mutableListOf<TimedLyricLine>()
        content.lineSequence().forEach { rawLine ->
            val line = rawLine.trim()
            val timestamps = timestampPattern.findAll(line).toList()
            if (timestamps.isEmpty()) return@forEach
            val lyric = line.substring(timestamps.last().range.last + 1).trim()
            if (lyric.isBlank()) return@forEach
            timestamps.forEach { match ->
                val minutes = match.groupValues[1].toLong()
                val seconds = match.groupValues[2].toLong()
                val fraction = match.groupValues[3].padEnd(3, '0').take(3).toLongOrNull() ?: 0L
                parsed += TimedLyricLine((minutes * 60 + seconds) * 1000 + fraction, lyric)
            }
        }
        return parsed.sortedBy { it.startMs }
    }
}

object M3uPlaylistCodec {
    /**
     * Imports absolute URIs and absolute local paths. Relative paths are deliberately skipped:
     * Android's document picker grants access to the playlist file, not to its sibling media.
     * Converting a relative path against the app's working directory creates a broken URI.
     */
    fun parse(content: String): List<BexMediaItem> {
        var pendingTitle: String? = null
        var pendingDurationMs = 0L
        return content.lineSequence()
            .map { it.trim().removePrefix("\uFEFF") }
            .filter { it.isNotBlank() }
            .mapNotNull { line ->
                if (line.startsWith("#EXTINF:", true)) {
                    val metadata = line.substringAfter(':')
                    val seconds = metadata.substringBefore(',').toDoubleOrNull()
                    pendingDurationMs = seconds?.takeIf { it >= 0.0 }?.let { (it * 1000.0).toLong() } ?: 0L
                    pendingTitle = metadata.substringAfter(',', "").trim().takeIf { it.isNotBlank() }
                    null
                } else if (line.startsWith("#")) {
                    null
                } else {
                    val isAbsoluteUri = line.startsWith("http://", true) ||
                        line.startsWith("https://", true) ||
                        line.startsWith("content://", true) ||
                        line.startsWith("file://", true) ||
                        line.startsWith("rtsp://", true)
                    val isAbsolutePath = line.startsWith("/")
                    if (!isAbsoluteUri && !isAbsolutePath) {
                        pendingTitle = null
                        pendingDurationMs = 0L
                        return@mapNotNull null
                    }

                    val uri = if (isAbsoluteUri) line else Uri.fromFile(File(line)).toString()
                    val name = pendingTitle ?: line.substringAfterLast('/').substringAfterLast('\\').substringBefore('?')
                    val lower = line.substringBefore('?').lowercase(Locale.ROOT)
                    val kind = when {
                        lower.endsWith(".mp3") || lower.endsWith(".m4a") || lower.endsWith(".flac") ||
                            lower.endsWith(".wav") || lower.endsWith(".ogg") || lower.endsWith(".aac") -> MediaKind.AUDIO
                        lower.endsWith(".m3u8") || lower.endsWith(".mpd") -> MediaKind.STREAM
                        else -> MediaKind.VIDEO
                    }
                    val item = BexMediaItem(
                        uri = uri,
                        title = name.ifBlank { "Playlist item" },
                        subtitle = "Imported M3U playlist",
                        kind = kind,
                        durationMs = pendingDurationMs,
                        isRemoteStream = uri.startsWith("http", true) || uri.startsWith("rtsp://", true),
                    )
                    pendingTitle = null
                    pendingDurationMs = 0L
                    item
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
