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
