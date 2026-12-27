package com.example.data.repository

import android.net.Uri
import android.util.Xml
import com.example.data.db.BexDao
import com.example.data.db.DownloadEntity
import com.example.data.model.DownloadSourceItem
import com.example.data.model.DownloadSourceKind
import com.example.data.model.MediaKind
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import org.xmlpull.v1.XmlPullParser
import java.io.BufferedInputStream
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

class BexDownloadRepository(
    private val dao: BexDao,
    private val workspaceRoot: File,
    private val onFileCompleted: () -> Unit,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val activeJobs = ConcurrentHashMap<String, Job>()

    val downloads: Flow<List<DownloadEntity>> = dao.observeDownloads()

    fun enqueueDownload(
        url: String,
        title: String? = null,
        kind: MediaKind? = null,
        sourceLabel: String = "Direct Link",
    ): String {
        val cleanUrl = url.trim()
        val inferredKind = kind ?: inferKindFromUrl(cleanUrl)
        val rawFileName = guessFileNameFromUrl(cleanUrl, inferredKind)
        val displayTitle = title?.trim()?.ifEmpty { null }
            ?: rawFileName.substringBeforeLast('.').replace('_', ' ').replace('-', ' ').trim()
                .ifEmpty { "Downloaded Media" }
        val targetFolder = when (inferredKind) {
            MediaKind.AUDIO -> File(workspaceRoot, "Music")
            MediaKind.VIDEO, MediaKind.STREAM -> File(workspaceRoot, "Videos")
            MediaKind.IMAGE -> File(workspaceRoot, "Photos")
        }.apply { mkdirs() }
        val targetFile = uniqueFile(targetFolder, rawFileName)
        val id = UUID.randomUUID().toString()

        val entity = DownloadEntity(
            id = id,
            url = cleanUrl,
            title = displayTitle,
            fileName = targetFile.name,
            localPath = targetFile.absolutePath,
            kind = inferredKind.name,
            sourceLabel = sourceLabel,
            status = "QUEUED",
        )

        scope.launch {
            dao.upsertDownload(entity)
            startDownloadJob(entity)
        }
        return id
    }

    fun retryDownload(entity: DownloadEntity) {
        scope.launch {
            dao.updateDownloadProgress(entity.id, "QUEUED", 0L, entity.totalBytes, 0L, null)
            startDownloadJob(entity.copy(status = "QUEUED", downloadedBytes = 0L, errorMessage = null))
        }
    }

    fun cancelDownload(id: String) {
        activeJobs.remove(id)?.cancel()
        scope.launch {
            dao.updateDownloadProgress(id, "CANCELLED", 0L, -1L, 0L, "Cancelled by user")
        }
    }

    fun deleteDownload(entity: DownloadEntity, deleteFile: Boolean) {
        activeJobs.remove(entity.id)?.cancel()
        scope.launch {
            if (deleteFile) {
                runCatching { File(entity.localPath).delete() }
            }
            dao.deleteDownload(entity.id)
        }
    }

    fun clearFinished() {
        scope.launch { dao.clearFinishedDownloads() }
    }

    private fun startDownloadJob(entity: DownloadEntity) {
        activeJobs.remove(entity.id)?.cancel()
        val job = scope.launch {
            var connection: HttpURLConnection? = null
            var tempFile = File(entity.localPath + ".part")
            try {
                if (!entity.url.startsWith("http://") && !entity.url.startsWith("https://")) {
                    throw IllegalArgumentException("Only http:// and https:// URLs are supported")
                }

                dao.updateDownloadProgress(entity.id, "DOWNLOADING", 0L, -1L, 0L, null)
                connection = openFollowingRedirects(entity.url)

                val statusCode = connection.responseCode
                if (statusCode !in 200..299) {
                    throw IllegalStateException("Server returned HTTP $statusCode")
                }

                val totalBytes = connection.contentLengthLong
                val contentType = connection.contentType.orEmpty().lowercase(Locale.ROOT)
                val disposition = connection.getHeaderField("Content-Disposition")
                val resolvedName = resolveFileName(disposition, entity.url, contentType, entity.fileName)
                val parentDir = File(entity.localPath).parentFile ?: File(workspaceRoot, "Downloads")
                val finalFile = uniqueFile(parentDir.apply { mkdirs() }, resolvedName)
                tempFile = File(finalFile.absolutePath + ".part")

                val buffer = ByteArray(16 * 1024)
                var downloaded = 0L
                var lastReportMs = System.currentTimeMillis()
                var bytesSinceReport = 0L

                BufferedInputStream(connection.inputStream).use { input ->
                    FileOutputStream(tempFile).use { output ->
                        var read = input.read(buffer)
                        while (read != -1) {
                            output.write(buffer, 0, read)
                            downloaded += read
                            bytesSinceReport += read

                            val now = System.currentTimeMillis()
                            val elapsed = now - lastReportMs
                            if (elapsed >= 350L) {
                                val speed = (bytesSinceReport * 1000L) / elapsed.coerceAtLeast(1L)
                                dao.updateDownloadProgress(
                                    id = entity.id,
                                    status = "DOWNLOADING",
                                    downloadedBytes = downloaded,
                                    totalBytes = totalBytes,
                                    speed = speed,
                                    error = null,
                                    now = now,
                                )
                                lastReportMs = now
                                bytesSinceReport = 0L
                            }
                            read = input.read(buffer)
                        }
                        output.flush()
                    }
                }

                if (finalFile.exists()) finalFile.delete()
                if (!tempFile.renameTo(finalFile)) {
                    tempFile.copyTo(finalFile, overwrite = true)
                    tempFile.delete()
                }

                dao.completeDownload(
                    id = entity.id,
                    fileName = finalFile.name,
                    localPath = finalFile.absolutePath,
                    status = "COMPLETED",
                    downloadedBytes = downloaded,
                    totalBytes = if (totalBytes > 0L) totalBytes else downloaded,
                )
                onFileCompleted()
            } catch (e: CancellationException) {
                runCatching { tempFile.delete() }
                dao.updateDownloadProgress(entity.id, "CANCELLED", 0L, -1L, 0L, "Cancelled")
            } catch (e: Exception) {
                runCatching { tempFile.delete() }
                dao.updateDownloadProgress(
                    id = entity.id,
                    status = "FAILED",
                    downloadedBytes = 0L,
                    totalBytes = -1L,
                    speed = 0L,
                    error = e.localizedMessage ?: "Download failed",
                )
            } finally {
                runCatching { connection?.disconnect() }
                activeJobs.remove(entity.id)
            }
        }
        activeJobs[entity.id] = job
    }

    /**
     * Searches the public, legal Internet Archive catalog for downloadable open-license
     * music, audio, and movies. No API key required.
     */
    suspend fun searchInternetArchive(
        query: String,
        kind: DownloadSourceKind,
    ): Result<List<DownloadSourceItem>> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanQuery = query.trim()
            if (cleanQuery.isEmpty()) return@runCatching emptyList()

            val mediaFilter = when (kind) {
                DownloadSourceKind.MUSIC -> "AND mediatype:audio"
                DownloadSourceKind.MOVIES -> "AND mediatype:movies"
                DownloadSourceKind.PODCAST -> "AND mediatype:audio"
                DownloadSourceKind.ALL -> "AND (mediatype:audio OR mediatype:movies)"
            }

            val q = URLEncoder.encode("($cleanQuery) $mediaFilter", "UTF-8")
            val endpoint = "https://archive.org/advancedsearch.php?q=$q&fl[]=identifier&fl[]=title&fl[]=creator&fl[]=mediatype&rows=20&page=1&output=json"

            val jsonText = fetchText(endpoint)
            val docs = JSONObject(jsonText).getJSONObject("response").getJSONArray("docs")
            val results = mutableListOf<DownloadSourceItem>()

            for (i in 0 until docs.length()) {
                val obj = docs.getJSONObject(i)
                val identifier = obj.optString("identifier")
                if (identifier.isBlank()) continue
                val title = obj.optString("title", identifier)
                val creator = obj.optString("creator", "Internet Archive")
                val mediaType = obj.optString("mediatype", "audio")
                val isVideo = mediaType == "movies"
                results.add(
                    DownloadSourceItem(
                        id = "ia_$identifier",
                        title = title,
                        creator = creator,
                        sourceLabel = if (isVideo) "Archive.org Movies" else "Archive.org Audio",
                        kind = if (isVideo) MediaKind.VIDEO else MediaKind.AUDIO,
                        downloadUrl = "",
                        formatBadge = if (isVideo) "MP4 / MKV" else "MP3 / FLAC",
                        archiveIdentifier = identifier,
                    )
                )
            }
            results
        }
    }

    /**
     * Resolves the best direct MP4/MP3/FLAC/OGG downloadable file from an Internet Archive item.
     */
    suspend fun resolveArchiveItemUrl(identifier: String, preferVideo: Boolean): Result<Pair<String, Long>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val metaUrl = "https://archive.org/metadata/${URLEncoder.encode(identifier, "UTF-8")}"
                val jsonText = fetchText(metaUrl)
                val files = JSONObject(jsonText).optJSONArray("files")
                    ?: throw IllegalStateException("No downloadable files found for this item")

                val preferredExts = if (preferVideo) {
                    listOf(".mp4", ".webm", ".mkv", ".ogv")
                } else {
                    listOf(".mp3", ".flac", ".m4a", ".ogg", ".wav")
                }

                var bestName: String? = null
                var bestSize = 0L
                var bestRank = Int.MAX_VALUE

                for (i in 0 until files.length()) {
                    val f = files.getJSONObject(i)
                    val name = f.optString("name")
                    val lower = name.lowercase(Locale.ROOT)
                    val rank = preferredExts.indexOfFirst { lower.endsWith(it) }
                    if (rank >= 0) {
                        val size = f.optString("size").toLongOrNull() ?: 0L
                        if (rank < bestRank || (rank == bestRank && size > bestSize && size < 900_000_000L)) {
                            bestRank = rank
                            bestName = name
                            bestSize = size
                        }
                    }
                }

                val chosen = bestName ?: throw IllegalStateException("No compatible media file found")
                val encodedName = chosen.split("/").joinToString("/") { Uri.encode(it) }
                "https://archive.org/download/$identifier/$encodedName" to bestSize
            }
        }


    /**
     * Searches Wikimedia Commons for freely licensed audio and video files.
     * Commons exposes original file URLs and license metadata through its public API.
     */
    suspend fun searchWikimediaCommons(
        query: String,
        kind: DownloadSourceKind,
    ): Result<List<DownloadSourceItem>> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanQuery = query.trim()
            if (cleanQuery.isEmpty()) return@runCatching emptyList()
            val encoded = URLEncoder.encode(cleanQuery, "UTF-8")
            val endpoint = "https://commons.wikimedia.org/w/api.php?action=query&generator=search&gsrsearch=$encoded&gsrnamespace=6&gsrlimit=30&prop=imageinfo&iiprop=url%7Csize%7Cmime%7Cextmetadata&format=json"
            val root = JSONObject(fetchText(endpoint))
            val pages = root.optJSONObject("query")?.optJSONObject("pages")
                ?: return@runCatching emptyList()
            val results = mutableListOf<DownloadSourceItem>()
            val keys = pages.keys()
            while (keys.hasNext() && results.size < 18) {
                val page = pages.optJSONObject(keys.next()) ?: continue
                val info = page.optJSONArray("imageinfo")?.optJSONObject(0) ?: continue
                val mime = info.optString("mime").lowercase(Locale.ROOT)
                val isAudio = mime.startsWith("audio/")
                val isVideo = mime.startsWith("video/")
                if (!isAudio && !isVideo) continue
                if (kind == DownloadSourceKind.MUSIC && !isAudio) continue
                if (kind == DownloadSourceKind.MOVIES && !isVideo) continue
                if (kind == DownloadSourceKind.PODCAST) continue
                val url = info.optString("url")
                if (!url.startsWith("https://")) continue
                val metadata = info.optJSONObject("extmetadata")
                val artist = metadata?.optJSONObject("Artist")?.optString("value").orEmpty()
                    .replace(Regex("<[^>]*>"), "").trim()
                val license = metadata?.optJSONObject("LicenseShortName")?.optString("value").orEmpty()
                    .replace(Regex("<[^>]*>"), "").trim()
                val creator = listOf(artist.ifBlank { "Wikimedia Commons contributor" }, license)
                    .filter { it.isNotBlank() }.joinToString(" • ")
                val bytes = info.optLong("size", 0L)
                val ext = url.substringBefore('?').substringAfterLast('.', "").uppercase(Locale.ROOT)
                results.add(
                    DownloadSourceItem(
                        id = "commons_${page.optString("pageid")}",
                        title = page.optString("title").substringAfter("File:").ifBlank { "Commons media" },
                        creator = creator,
                        sourceLabel = "Wikimedia Commons",
                        kind = if (isAudio) MediaKind.AUDIO else MediaKind.VIDEO,
                        downloadUrl = url,
                        formatBadge = ext.ifBlank { mime.substringAfter('/') }.take(6),
                        sizeBytes = bytes,
                    )
                )
            }
            results
        }
    }

    /**
     * Parses any public Podcast RSS / Atom XML feed into downloadable audio or video episodes.
     */
    /** Search Audius' public catalogue; tracks are streamed from the provider. */
    suspend fun searchAudiusTracks(query: String): Result<List<DownloadSourceItem>> = withContext(Dispatchers.IO) {
        runCatching {
            val clean = query.trim()
            if (clean.isEmpty()) return@runCatching emptyList()
            val encoded = URLEncoder.encode(clean, "UTF-8")
            val endpoint = "https://discoveryprovider.audius.co/v1/tracks/search?query=$encoded&app_name=Bex"
            val tracks = JSONObject(fetchText(endpoint)).optJSONArray("data") ?: return@runCatching emptyList()
            buildList {
                for (i in 0 until minOf(tracks.length(), 20)) {
                    val track = tracks.optJSONObject(i) ?: continue
                    val id = track.optString("id")
                    val title = track.optString("title")
                    if (id.isBlank() || title.isBlank()) continue
                    val artist = track.optJSONObject("user")?.optString("name").orEmpty().ifBlank { "Audius artist" }
                    val seconds = track.optLong("duration", 0L)
                    val duration = if (seconds > 0) "%d:%02d".format(Locale.ROOT, seconds / 60, seconds % 60) else ""
                    add(DownloadSourceItem(id = "audius_$id", title = title, creator = artist, sourceLabel = "Audius • Open Music", kind = MediaKind.AUDIO, downloadUrl = "https://discoveryprovider.audius.co/v1/tracks/$id/stream?app_name=Bex", formatBadge = "Stream", durationText = duration, downloadAllowed = false))
                }
            }
        }
    }
    suspend fun fetchPodcastFeed(feedUrl: String): Result<List<DownloadSourceItem>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val cleanUrl = feedUrl.trim()
                if (!cleanUrl.startsWith("http://") && !cleanUrl.startsWith("https://")) {
                    throw IllegalArgumentException("Enter a valid http:// or https:// RSS feed URL")
                }
                val xmlText = fetchText(cleanUrl)
                val parser = Xml.newPullParser()
                parser.setInput(xmlText.reader())

                val items = mutableListOf<DownloadSourceItem>()
                var inItem = false
                var channelTitle = "Podcast Feed"
                var itemTitle = ""
                var itemAuthor = ""
                var enclosureUrl = ""
                var enclosureType = ""
                var enclosureLen = 0L
                var durationText = ""

                var event = parser.eventType
                while (event != XmlPullParser.END_DOCUMENT && items.size < 40) {
                    val tag = parser.name?.lowercase(Locale.ROOT)
                    when (event) {
                        XmlPullParser.START_TAG -> {
                            when (tag) {
                                "item", "entry" -> {
                                    inItem = true
                                    itemTitle = ""
                                    itemAuthor = ""
                                    enclosureUrl = ""
                                    enclosureType = ""
                                    enclosureLen = 0L
                                    durationText = ""
                                }
                                "title" -> {
                                    val t = runCatching { parser.nextText().trim() }.getOrDefault("")
                                    if (inItem) itemTitle = t else if (t.isNotBlank()) channelTitle = t
                                }
                                "author", "itunes:author" -> {
                                    val a = runCatching { parser.nextText().trim() }.getOrDefault("")
                                    if (inItem) itemAuthor = a
                                }
                                "itunes:duration", "duration" -> {
                                    if (inItem) durationText = runCatching { parser.nextText().trim() }.getOrDefault("")
                                }
                                "enclosure" -> {
                                    if (inItem) {
                                        enclosureUrl = parser.getAttributeValue(null, "url").orEmpty()
                                        enclosureType = parser.getAttributeValue(null, "type").orEmpty()
                                        enclosureLen = parser.getAttributeValue(null, "length")?.toLongOrNull() ?: 0L
                                    }
                                }
                            }
                        }
                        XmlPullParser.END_TAG -> {
                            if ((tag == "item" || tag == "entry") && inItem) {
                                inItem = false
                                if (enclosureUrl.startsWith("http")) {
                                    val isVideo = enclosureType.startsWith("video/") || inferKindFromUrl(enclosureUrl) == MediaKind.VIDEO
                                    items.add(
                                        DownloadSourceItem(
                                            id = "rss_${enclosureUrl.hashCode()}",
                                            title = itemTitle.ifBlank { "Episode ${items.size + 1}" },
                                            creator = itemAuthor.ifBlank { channelTitle },
                                            sourceLabel = "Podcast RSS",
                                            kind = if (isVideo) MediaKind.VIDEO else MediaKind.AUDIO,
                                            downloadUrl = enclosureUrl,
                                            formatBadge = enclosureUrl.substringAfterLast('.').substringBefore('?').uppercase(Locale.ROOT).take(4).ifBlank { "MP3" },
                                            sizeBytes = enclosureLen,
                                            durationText = durationText,
                                        )
                                    )
                                }
                            }
                        }
                    }
                    event = parser.next()
                }
                if (items.isEmpty()) throw IllegalStateException("No downloadable media enclosures found in this RSS feed")
                items
            }
        }

    private fun openFollowingRedirects(startUrl: String): HttpURLConnection {
        var currentUrl = startUrl
        var redirects = 0
        while (redirects < 6) {
            val conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                connectTimeout = 15_000
                readTimeout = 30_000
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", "BexMediaStudio/1.0 (Android)")
            }
            conn.connect()
            val code = conn.responseCode
            if (code in 301..308) {
                val loc = conn.getHeaderField("Location") ?: return conn
                conn.disconnect()
                currentUrl = URL(URL(currentUrl), loc).toString()
                redirects++
            } else {
                return conn
            }
        }
        throw IllegalStateException("Too many redirects")
    }

    private fun fetchText(urlString: String): String {
        val conn = openFollowingRedirects(urlString)
        return try {
            conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }

    private fun resolveFileName(
        contentDisposition: String?,
        url: String,
        contentType: String,
        fallback: String,
    ): String {
        val fromHeader = contentDisposition?.let { header ->
            Regex("""filename\*?=(?:UTF-8'')?"?([^";]+)""", RegexOption.IGNORE_CASE)
                .find(header)?.groupValues?.getOrNull(1)
        }
        val candidate = sanitize(fromHeader ?: fallback)
        return if (candidate.contains('.')) {
            candidate
        } else {
            val ext = when {
                contentType.contains("audio/mpeg") -> "mp3"
                contentType.contains("audio/flac") -> "flac"
                contentType.contains("audio/ogg") -> "ogg"
                contentType.contains("audio/mp4") -> "m4a"
                contentType.contains("audio/wav") -> "wav"
                contentType.contains("video/webm") -> "webm"
                contentType.contains("video/x-matroska") -> "mkv"
                contentType.contains("video/mp4") -> "mp4"
                else -> url.substringAfterLast('.').substringBefore('?').lowercase(Locale.ROOT)
                    .takeIf { it.length in 2..5 } ?: "bin"
            }
            "$candidate.$ext"
        }
    }

    private fun guessFileNameFromUrl(url: String, kind: MediaKind): String {
        val seg = Uri.parse(url).lastPathSegment?.substringBefore('?')?.trim().orEmpty()
        val clean = sanitize(seg)
        return if (clean.isNotBlank() && clean.contains('.')) {
            clean
        } else {
            val ext = if (kind == MediaKind.AUDIO) "mp3" else "mp4"
            "${clean.ifBlank { "bex_media_${System.currentTimeMillis() % 100000}" }}.$ext"
        }
    }

    private fun inferKindFromUrl(url: String): MediaKind {
        val lower = url.substringBefore('?').lowercase(Locale.ROOT)
        return when {
            lower.endsWith(".mp3") || lower.endsWith(".flac") || lower.endsWith(".m4a") ||
                lower.endsWith(".ogg") || lower.endsWith(".wav") || lower.endsWith(".opus") ||
                lower.endsWith(".aac") -> MediaKind.AUDIO
            lower.endsWith(".jpg") || lower.endsWith(".jpeg") || lower.endsWith(".png") ||
                lower.endsWith(".webp") || lower.endsWith(".gif") -> MediaKind.IMAGE
            else -> MediaKind.VIDEO
        }
    }

    private fun sanitize(raw: String): String {
        return raw.trim().replace(Regex("[\\\\/:*?\"<>|]"), "_")
    }

    private fun uniqueFile(dir: File, desiredName: String): File {
        var candidate = File(dir, desiredName)
        if (!candidate.exists()) return candidate
        val dot = desiredName.lastIndexOf('.')
        val base = if (dot > 0) desiredName.substring(0, dot) else desiredName
        val ext = if (dot > 0) desiredName.substring(dot) else ""
        var count = 1
        while (candidate.exists()) {
            candidate = File(dir, "${base}_(${count})${ext}")
            count++
        }
        return candidate
    }

    companion object {
        // Real, open-license Creative Commons / public domain direct downloads ready to test immediately
        val featuredOpenDownloads: List<DownloadSourceItem> = listOf(
            DownloadSourceItem(
                id = "cc_bbb_hd",
                title = "Big Buck Bunny (HD)",
                creator = "Blender Foundation • CC BY 3.0",
                sourceLabel = "Open Cinema",
                kind = MediaKind.VIDEO,
                downloadUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/BigBuckBunny.mp4",
                formatBadge = "MP4",
                durationText = "9:56",
            ),
            DownloadSourceItem(
                id = "cc_sintel",
                title = "Sintel",
                creator = "Blender Foundation • CC BY 3.0",
                sourceLabel = "Open Cinema",
                kind = MediaKind.VIDEO,
                downloadUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/Sintel.mp4",
                formatBadge = "MP4",
                durationText = "14:48",
            ),
            DownloadSourceItem(
                id = "cc_tos",
                title = "Tears of Steel",
                creator = "Blender Foundation • CC BY 3.0",
                sourceLabel = "Open Cinema",
                kind = MediaKind.VIDEO,
                downloadUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/TearsOfSteel.mp4",
                formatBadge = "MP4",
                durationText = "12:14",
            ),
            DownloadSourceItem(
                id = "cc_bbb_lite",
                title = "Big Buck Bunny (Compact)",
                creator = "Open Sample • Low Data",
                sourceLabel = "Open Cinema",
                kind = MediaKind.VIDEO,
                downloadUrl = "https://storage.googleapis.com/exoplayer-test-media-0/BigBuckBunny_320x180.mp4",
                formatBadge = "MP4",
                durationText = "9:56",
            ),
            DownloadSourceItem(
                id = "cc_exo_audio",
                title = "Studio Audio Test Track",
                creator = "ExoPlayer Open Media Sample",
                sourceLabel = "Open Music",
                kind = MediaKind.AUDIO,
                downloadUrl = "https://storage.googleapis.com/exoplayer-test-media-0/play.mp3",
                formatBadge = "MP3",
            ),
        )
    }
}
