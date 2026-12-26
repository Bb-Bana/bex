package com.example.data.repository

import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Environment
import android.os.StatFs
import android.provider.OpenableColumns
import android.webkit.MimeTypeMap
import androidx.core.content.FileProvider
import androidx.documentfile.provider.DocumentFile
import com.example.data.model.BexFileNode
import com.example.data.model.BexMediaItem
import com.example.data.model.DuplicateGroup
import com.example.data.model.FileCategory
import com.example.data.model.FileInspectorInfo
import com.example.data.model.MediaKind
import com.example.data.model.SortOption
import com.example.data.model.StorageStats
import com.example.data.model.ZipEntryInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStream
import java.security.MessageDigest
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

class BexFileRepository(private val context: Context) {

    val workspaceRoot: File = File(context.filesDir, "workspace").apply {
        if (!exists()) mkdirs()
        listOf("Videos", "Music", "Photos", "Documents", "Archives", "Downloads").forEach { sub ->
            File(this, sub).mkdirs()
        }
        val welcome = File(File(this, "Documents"), "Welcome_to_Bex.md")
        if (!welcome.exists()) {
            welcome.writeText(
                """
                # Welcome to Bex

                Bex is your unified high-precision **Media Player** and **Files Manager**.

                ## Quick tips
                - Tap **Mount Folder** to connect Downloads, Music, Movies, or any SD card directory using Android's zero-permission Storage Access Framework.
                - Tap **Pick Gallery** to play videos or inspect photos instantly.
                - Long-press any file to multi-select for batch **Copy**, **Move**, **Compress ZIP**, or **Trash**.
                - Tap any text, JSON, XML, SRT, or Markdown file to open the built-in **Editor**.
                - Use **Inspector** to compute live **MD5 / SHA-1 / SHA-256** checksums and media codecs.
                - Open the **Tools** tab to scan device storage and find exact SHA-256 duplicate files.
                """.trimIndent()
            )
        }
    }

    val trashRoot: File = File(context.filesDir, "trash").apply {
        if (!exists()) mkdirs()
    }

    suspend fun listWorkspaceDirectory(
        dir: File = workspaceRoot,
        showHidden: Boolean = false,
        sort: SortOption = SortOption.NAME_ASC,
        isTrash: Boolean = false,
    ): List<BexFileNode> = withContext(Dispatchers.IO) {
        val target = if (dir.exists() && dir.isDirectory) dir else workspaceRoot
        val children = target.listFiles()?.toList().orEmpty()
        children
            .filter { showHidden || !it.name.startsWith(".") }
            .map { file -> file.toNode(isTrashed = isTrash) }
            .sortNodes(sort)
    }

    suspend fun listSafDirectory(
        treeUriString: String,
        showHidden: Boolean = false,
        sort: SortOption = SortOption.NAME_ASC,
    ): List<BexFileNode> = withContext(Dispatchers.IO) {
        val uri = Uri.parse(treeUriString)
        val doc = DocumentFile.fromTreeUri(context, uri)
            ?: DocumentFile.fromSingleUri(context, uri)
            ?: return@withContext emptyList()
        doc.listFiles()
            .filter { it.name != null && (showHidden || !it.name!!.startsWith(".")) }
            .map { it.toNode() }
            .sortNodes(sort)
    }

    suspend fun searchWorkspace(
        query: String,
        showHidden: Boolean = false,
        root: File = workspaceRoot,
    ): List<BexFileNode> = withContext(Dispatchers.IO) {
        val q = query.trim().lowercase(Locale.ROOT)
        if (q.isEmpty()) return@withContext emptyList()
        val results = mutableListOf<BexFileNode>()
        root.walkTopDown()
            .onEnter { showHidden || !it.name.startsWith(".") || it == root }
            .forEach { file ->
                if (file != root && file.name.lowercase(Locale.ROOT).contains(q)) {
                    results.add(file.toNode())
                }
            }
        results.sortedByDescending { it.isDirectory }
    }

    suspend fun createFolder(parentPathOrUri: String, isSaf: Boolean, name: String): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                val safeName = sanitizeName(name)
                if (safeName.isEmpty()) throw IllegalArgumentException("Folder name cannot be empty")
                if (isSaf) {
                    val parent = DocumentFile.fromTreeUri(context, Uri.parse(parentPathOrUri))
                        ?: throw IllegalStateException("Cannot access folder")
                    val created = parent.createDirectory(safeName)
                        ?: throw IllegalStateException("Could not create folder")
                    created.uri.toString()
                } else {
                    val target = File(File(parentPathOrUri), safeName)
                    if (target.exists()) throw IllegalStateException("A file or folder with that name already exists")
                    if (!target.mkdirs()) throw IllegalStateException("Could not create folder")
                    target.absolutePath
                }
            }
        }

    suspend fun createTextFile(
        parentPathOrUri: String,
        isSaf: Boolean,
        name: String,
        initialContent: String = "",
    ): Result<BexFileNode> = withContext(Dispatchers.IO) {
        runCatching {
            val safeName = sanitizeName(name)
            if (safeName.isEmpty()) throw IllegalArgumentException("File name cannot be empty")
            if (isSaf) {
                val parent = DocumentFile.fromTreeUri(context, Uri.parse(parentPathOrUri))
                    ?: throw IllegalStateException("Cannot access folder")
                val mime = BexFileRepository.guessMimeType(safeName)
                val created = parent.createFile(mime, safeName)
                    ?: throw IllegalStateException("Could not create file")
                context.contentResolver.openOutputStream(created.uri)?.use { out ->
                    out.write(initialContent.toByteArray(Charsets.UTF_8))
                }
                created.toNode()
            } else {
                val target = uniqueFile(File(parentPathOrUri), safeName)
                target.writeText(initialContent, Charsets.UTF_8)
                target.toNode()
            }
        }
    }

    suspend fun readTextFile(node: BexFileNode): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val maxBytes = 2 * 1024 * 1024 // 2 MB editor cap for snappy UI
            val input: InputStream = if (node.isSaf) {
                context.contentResolver.openInputStream(Uri.parse(node.pathOrUri))
                    ?: throw IllegalStateException("Cannot open file stream")
            } else {
                FileInputStream(File(node.pathOrUri))
            }
            input.use { stream ->
                val bytes = stream.readNBytesCompat(maxBytes)
                String(bytes, Charsets.UTF_8)
            }
        }
    }

    suspend fun writeTextFile(node: BexFileNode, content: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val bytes = content.toByteArray(Charsets.UTF_8)
                if (node.isSaf) {
                    val out = context.contentResolver.openOutputStream(Uri.parse(node.pathOrUri), "wt")
                        ?: throw IllegalStateException("Cannot open file for writing")
                    out.use { it.write(bytes) }
                } else {
                    File(node.pathOrUri).writeBytes(bytes)
                }
            }
        }

    suspend fun rename(node: BexFileNode, newName: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val safeName = sanitizeName(newName)
                if (safeName.isEmpty()) throw IllegalArgumentException("Name cannot be empty")
                if (node.isSaf) {
                    val doc = DocumentFile.fromSingleUri(context, Uri.parse(node.pathOrUri))
                        ?: DocumentFile.fromTreeUri(context, Uri.parse(node.pathOrUri))
                        ?: throw IllegalStateException("File unavailable")
                    if (!doc.renameTo(safeName)) throw IllegalStateException("Rename failed")
                } else {
                    val src = File(node.pathOrUri)
                    val dst = File(src.parentFile, safeName)
                    if (dst.exists()) throw IllegalStateException("Destination already exists")
                    if (!src.renameTo(dst)) throw IllegalStateException("Rename failed")
                }
            }
        }

    suspend fun moveToTrash(node: BexFileNode): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            if (node.isSaf) {
                val doc = DocumentFile.fromSingleUri(context, Uri.parse(node.pathOrUri))
                    ?: DocumentFile.fromTreeUri(context, Uri.parse(node.pathOrUri))
                    ?: throw IllegalStateException("Item unavailable")
                if (!doc.delete()) throw IllegalStateException("Could not delete item")
            } else {
                val src = File(node.pathOrUri)
                if (!src.exists()) throw IllegalStateException("File not found")
                val targetName = "${System.currentTimeMillis()}__${src.name}"
                val dst = File(trashRoot, targetName)
                if (!src.renameTo(dst)) {
                    src.copyRecursively(dst, overwrite = true)
                    src.deleteRecursively()
                }
            }
        }
    }

    suspend fun deletePermanently(node: BexFileNode): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            if (node.isSaf) {
                val doc = DocumentFile.fromSingleUri(context, Uri.parse(node.pathOrUri))
                    ?: throw IllegalStateException("Item unavailable")
                if (!doc.delete()) throw IllegalStateException("Could not delete item")
            } else {
                val f = File(node.pathOrUri)
                if (f.exists() && !f.deleteRecursively()) {
                    throw IllegalStateException("Could not delete item")
                }
            }
        }
    }

    suspend fun restoreFromTrash(node: BexFileNode): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val src = File(node.pathOrUri)
            val cleanName = src.name.substringAfter("__", src.name)
            val restoreDir = File(workspaceRoot, "Downloads").apply { mkdirs() }
            val dst = uniqueFile(restoreDir, cleanName)
            if (!src.renameTo(dst)) {
                src.copyRecursively(dst, overwrite = true)
                src.deleteRecursively()
            }
        }
    }

    suspend fun emptyTrash(): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val items = trashRoot.listFiles()?.toList().orEmpty()
            var count = 0
            items.forEach {
                if (it.deleteRecursively()) count++
            }
            count
        }
    }

    suspend fun copyOrMoveToWorkspace(
        nodes: List<BexFileNode>,
        destDirPath: String,
        isMove: Boolean,
    ): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val destDir = File(destDirPath).apply { mkdirs() }
            var count = 0
            nodes.forEach { node ->
                if (node.isSaf) {
                    val uri = Uri.parse(node.pathOrUri)
                    val dst = uniqueFile(destDir, node.name)
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        FileOutputStream(dst).use { output -> input.copyTo(output) }
                    } ?: throw IllegalStateException("Unable to read ${node.name}")
                    if (isMove) {
                        DocumentFile.fromSingleUri(context, uri)?.delete()
                    }
                    count++
                } else {
                    val src = File(node.pathOrUri)
                    if (!src.exists()) return@forEach
                    if (src.absolutePath == destDir.absolutePath ||
                        (src.isDirectory && destDir.canonicalPath.startsWith(src.canonicalPath + File.separator))
                    ) {
                        throw IllegalStateException("Cannot copy folder into itself")
                    }
                    val dst = uniqueFile(destDir, src.name)
                    if (isMove) {
                        if (!src.renameTo(dst)) {
                            src.copyRecursively(dst, overwrite = false)
                            src.deleteRecursively()
                        }
                    } else {
                        src.copyRecursively(dst, overwrite = false)
                    }
                    count++
                }
            }
            count
        }
    }

    suspend fun importUrisToWorkspace(uris: List<Uri>, destDirPath: String): Result<Int> =
        withContext(Dispatchers.IO) {
            runCatching {
                val destDir = File(destDirPath).apply { mkdirs() }
                var count = 0
                uris.forEach { uri ->
                    val name = queryDisplayName(uri) ?: "imported_${System.currentTimeMillis()}"
                    val dst = uniqueFile(destDir, sanitizeName(name))
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        FileOutputStream(dst).use { output -> input.copyTo(output) }
                        count++
                    }
                }
                count
            }
        }

    suspend fun compressToZip(nodes: List<BexFileNode>, destDirPath: String, zipName: String): Result<File> =
        withContext(Dispatchers.IO) {
            runCatching {
                val cleanName = sanitizeName(zipName).let {
                    if (it.endsWith(".zip", ignoreCase = true)) it else "${it}.zip"
                }
                val zipFile = uniqueFile(File(destDirPath).apply { mkdirs() }, cleanName)
                ZipOutputStream(BufferedOutputStream(FileOutputStream(zipFile))).use { zos ->
                    nodes.forEach { node ->
                        if (node.isSaf) {
                            context.contentResolver.openInputStream(Uri.parse(node.pathOrUri))?.use { input ->
                                zos.putNextEntry(ZipEntry(node.name))
                                input.copyTo(zos)
                                zos.closeEntry()
                            }
                        } else {
                            val file = File(node.pathOrUri)
                            if (file.exists()) {
                                addFileToZip(zos, file, file.parentFile?.absolutePath ?: "")
                            }
                        }
                    }
                }
                zipFile
            }
        }

    private fun addFileToZip(zos: ZipOutputStream, file: File, basePath: String) {
        val relative = file.absolutePath.removePrefix(basePath).trimStart(File.separatorChar)
        if (file.isDirectory) {
            val children = file.listFiles().orEmpty()
            if (children.isEmpty()) {
                zos.putNextEntry(ZipEntry("${relative}/"))
                zos.closeEntry()
            } else {
                children.forEach { child -> addFileToZip(zos, child, basePath) }
            }
        } else {
            zos.putNextEntry(ZipEntry(relative))
            BufferedInputStream(FileInputStream(file)).use { it.copyTo(zos) }
            zos.closeEntry()
        }
    }

    suspend fun inspectZip(node: BexFileNode): Result<List<ZipEntryInfo>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val entries = mutableListOf<ZipEntryInfo>()
                val input: InputStream = if (node.isSaf) {
                    context.contentResolver.openInputStream(Uri.parse(node.pathOrUri))
                        ?: throw IllegalStateException("Cannot open archive")
                } else {
                    FileInputStream(File(node.pathOrUri))
                }
                ZipInputStream(BufferedInputStream(input)).use { zis ->
                    var entry = zis.nextEntry
                    while (entry != null) {
                        entries.add(
                            ZipEntryInfo(
                                name = entry.name,
                                sizeBytes = entry.size.coerceAtLeast(0L),
                                compressedSizeBytes = entry.compressedSize.coerceAtLeast(0L),
                                isDirectory = entry.isDirectory,
                            )
                        )
                        zis.closeEntry()
                        entry = zis.nextEntry
                    }
                }
                entries
            }
        }

    suspend fun extractZip(node: BexFileNode, destParentDir: File = workspaceRoot): Result<File> =
        withContext(Dispatchers.IO) {
            runCatching {
                val folderName = node.name.substringBeforeLast('.').ifBlank { "extracted" }
                val targetDir = uniqueFile(destParentDir, sanitizeName(folderName)).apply { mkdirs() }
                val canonicalTarget = targetDir.canonicalPath
                val input: InputStream = if (node.isSaf) {
                    context.contentResolver.openInputStream(Uri.parse(node.pathOrUri))
                        ?: throw IllegalStateException("Cannot open archive")
                } else {
                    FileInputStream(File(node.pathOrUri))
                }
                ZipInputStream(BufferedInputStream(input)).use { zis ->
                    var entry = zis.nextEntry
                    while (entry != null) {
                        val outFile = File(targetDir, entry.name)
                        // Prevent Zip Slip path traversal
                        if (!outFile.canonicalPath.startsWith(canonicalTarget + File.separator)) {
                            throw SecurityException("Blocked unsafe archive entry: ${entry.name}")
                        }
                        if (entry.isDirectory) {
                            outFile.mkdirs()
                        } else {
                            outFile.parentFile?.mkdirs()
                            BufferedOutputStream(FileOutputStream(outFile)).use { bos ->
                                zis.copyTo(bos)
                            }
                        }
                        zis.closeEntry()
                        entry = zis.nextEntry
                    }
                }
                targetDir
            }
        }

    suspend fun inspectFile(node: BexFileNode): FileInspectorInfo = withContext(Dispatchers.IO) {
        var width: Int? = null
        var height: Int? = null
        var durationMs: Long? = null
        var bitrateKbps: Int? = null
        var artist: String? = null
        var album: String? = null
        var frameRate: String? = null

        if (!node.isDirectory) {
            if (node.category == FileCategory.IMAGE) {
                runCatching {
                    val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    openInputStream(node)?.use { BitmapFactory.decodeStream(it, null, opts) }
                    if (opts.outWidth > 0 && opts.outHeight > 0) {
                        width = opts.outWidth
                        height = opts.outHeight
                    }
                }
            } else if (node.category == FileCategory.VIDEO || node.category == FileCategory.AUDIO) {
                val retriever = MediaMetadataRetriever()
                runCatching {
                    if (node.isSaf) {
                        retriever.setDataSource(context, Uri.parse(node.pathOrUri))
                    } else {
                        retriever.setDataSource(node.pathOrUri)
                    }
                    durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull()
                    bitrateKbps = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_BITRATE)?.toIntOrNull()?.div(1000)
                    width = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull()
                    height = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull()
                    artist = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)
                    album = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM)
                    frameRate = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_CAPTURE_FRAMERATE)
                }
                runCatching { retriever.release() }
            }
        }

        val md5 = if (!node.isDirectory) computeDigest(node, "MD5") else "—"
        val sha1 = if (!node.isDirectory) computeDigest(node, "SHA-1") else "—"
        val sha256 = if (!node.isDirectory) computeDigest(node, "SHA-256") else "—"

        FileInspectorInfo(
            node = node,
            md5 = md5,
            sha1 = sha1,
            sha256 = sha256,
            width = width,
            height = height,
            durationMs = durationMs,
            bitrateKbps = bitrateKbps,
            artist = artist,
            album = album,
            frameRate = frameRate,
            isComputingHashes = false,
        )
    }

    suspend fun analyzeStorage(): StorageStats = withContext(Dispatchers.IO) {
        val statFs = runCatching { StatFs(Environment.getDataDirectory().path) }.getOrNull()
        val total = statFs?.totalBytes ?: 0L
        val free = statFs?.availableBytes ?: 0L
        val used = (total - free).coerceAtLeast(0L)

        val categoryBytes = mutableMapOf<FileCategory, Long>()
        val categoryCounts = mutableMapOf<FileCategory, Int>()
        val allFiles = mutableListOf<BexFileNode>()
        var folders = 0
        var wsTotal = 0L

        workspaceRoot.walkTopDown().forEach { f ->
            if (f == workspaceRoot) return@forEach
            if (f.isDirectory) {
                folders++
            } else {
                val node = f.toNode()
                allFiles.add(node)
                wsTotal += node.sizeBytes
                categoryBytes[node.category] = (categoryBytes[node.category] ?: 0L) + node.sizeBytes
                categoryCounts[node.category] = (categoryCounts[node.category] ?: 0) + 1
            }
        }

        var trashTotal = 0L
        trashRoot.walkTopDown().filter { it.isFile }.forEach { trashTotal += it.length() }

        StorageStats(
            deviceTotalBytes = total,
            deviceFreeBytes = free,
            deviceUsedBytes = used,
            workspaceTotalBytes = wsTotal,
            trashBytes = trashTotal,
            categoryBytes = categoryBytes,
            categoryCounts = categoryCounts,
            largestFiles = allFiles.sortedByDescending { it.sizeBytes }.take(10),
            totalFileCount = allFiles.size,
            totalFolderCount = folders,
            isScanning = false,
        )
    }

    suspend fun findDuplicates(): List<DuplicateGroup> = withContext(Dispatchers.IO) {
        val bySize = mutableMapOf<Long, MutableList<BexFileNode>>()
        workspaceRoot.walkTopDown()
            .filter { it.isFile && it.length() > 0L }
            .forEach { file ->
                val node = file.toNode()
                bySize.getOrPut(node.sizeBytes) { mutableListOf() }.add(node)
            }

        val groups = mutableListOf<DuplicateGroup>()
        bySize.values.filter { it.size > 1 }.forEach { sameSizeList ->
            val byHash = mutableMapOf<String, MutableList<BexFileNode>>()
            sameSizeList.forEach { node ->
                val hash = computeDigest(node, "SHA-256")
                if (hash.isNotBlank() && hash != "Unavailable") {
                    byHash.getOrPut(hash) { mutableListOf() }.add(node)
                }
            }
            byHash.forEach { (hash, files) ->
                if (files.size > 1) {
                    groups.add(DuplicateGroup(sha256 = hash, sizeBytes = files.first().sizeBytes, files = files))
                }
            }
        }
        groups.sortedByDescending { it.wastedBytes }
    }

    fun getShareUri(node: BexFileNode): Uri {
        return if (node.isSaf) {
            Uri.parse(node.pathOrUri)
        } else {
            FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                File(node.pathOrUri),
            )
        }
    }

    fun createShareIntent(nodes: List<BexFileNode>): Intent? {
        if (nodes.isEmpty()) return null
        return if (nodes.size == 1) {
            val node = nodes.first()
            Intent(Intent.ACTION_SEND).apply {
                type = node.mimeType.ifBlank { "*/*" }
                putExtra(Intent.EXTRA_STREAM, getShareUri(node))
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        } else {
            val uris = ArrayList(nodes.map { getShareUri(it) })
            Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                type = "*/*"
                putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        }
    }

    fun nodeToMediaItem(node: BexFileNode): BexMediaItem {
        val kind = when (node.category) {
            FileCategory.AUDIO -> MediaKind.AUDIO
            FileCategory.IMAGE -> MediaKind.IMAGE
            else -> MediaKind.VIDEO
        }
        val uri = if (node.isSaf) node.pathOrUri else Uri.fromFile(File(node.pathOrUri)).toString()
        return BexMediaItem(
            uri = uri,
            title = node.name,
            subtitle = if (node.isSaf) "Mounted Folder • ${node.extension.uppercase()}" else "Workspace • ${node.extension.uppercase()}",
            kind = kind,
            mimeType = node.mimeType,
            sizeBytes = node.sizeBytes,
            isRemoteStream = false,
        )
    }

    fun uriToMediaItem(uri: Uri): BexMediaItem {
        val name = queryDisplayName(uri) ?: uri.lastPathSegment ?: "Media Item"
        val mime = context.contentResolver.getType(uri) ?: BexFileRepository.guessMimeType(name)
        val size = queryFileSize(uri)
        val kind = when {
            mime.startsWith("audio/") -> MediaKind.AUDIO
            mime.startsWith("image/") -> MediaKind.IMAGE
            else -> MediaKind.VIDEO
        }
        return BexMediaItem(
            uri = uri.toString(),
            title = name,
            subtitle = mime.substringBefore('/').uppercase(Locale.ROOT) + " • Device File",
            kind = kind,
            mimeType = mime,
            sizeBytes = size,
            isRemoteStream = false,
        )
    }

    fun queryDisplayName(uri: Uri): String? {
        return runCatching {
            if (uri.scheme == "content") {
                context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                    if (c.moveToFirst()) c.getString(0) else null
                }
            } else {
                uri.lastPathSegment
            }
        }.getOrNull()
    }

    private fun queryFileSize(uri: Uri): Long {
        return runCatching {
            if (uri.scheme == "content") {
                context.contentResolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use { c ->
                    if (c.moveToFirst()) c.getLong(0) else 0L
                } ?: 0L
            } else {
                0L
            }
        }.getOrDefault(0L)
    }

    private fun openInputStream(node: BexFileNode): InputStream? {
        return runCatching {
            if (node.isSaf) context.contentResolver.openInputStream(Uri.parse(node.pathOrUri))
            else FileInputStream(File(node.pathOrUri))
        }.getOrNull()
    }

    private fun computeDigest(node: BexFileNode, algorithm: String): String {
        return runCatching {
            val md = MessageDigest.getInstance(algorithm)
            val buffer = ByteArray(16 * 1024)
            openInputStream(node)?.use { input ->
                var read = input.read(buffer)
                while (read != -1) {
                    md.update(buffer, 0, read)
                    read = input.read(buffer)
                }
            } ?: return "Unavailable"
            md.digest().joinToString("") { "%02x".format(it) }
        }.getOrElse { "Unavailable" }
    }

    private fun File.toNode(isTrashed: Boolean = false): BexFileNode {
        val displayName = if (isTrashed) name.substringAfter("__", name) else name
        val ext = if (isDirectory) "" else displayName.substringAfterLast('.', "").lowercase(Locale.ROOT)
        val mime = if (isDirectory) "resource/folder" else BexFileRepository.guessMimeType(displayName)
        return BexFileNode(
            id = absolutePath,
            name = displayName,
            pathOrUri = absolutePath,
            isDirectory = isDirectory,
            isSaf = false,
            sizeBytes = if (isDirectory) 0L else length(),
            lastModified = lastModified(),
            mimeType = mime,
            extension = ext,
            category = categorize(isDirectory, ext, mime),
            childCount = if (isDirectory) list()?.size ?: 0 else 0,
            isHidden = displayName.startsWith("."),
            isTrashed = isTrashed,
            canWrite = canWrite(),
        )
    }

    private fun DocumentFile.toNode(): BexFileNode {
        val displayName = name ?: "Unnamed"
        val ext = if (isDirectory) "" else displayName.substringAfterLast('.', "").lowercase(Locale.ROOT)
        val mime = if (isDirectory) "resource/folder" else (type ?: BexFileRepository.guessMimeType(displayName))
        return BexFileNode(
            id = uri.toString(),
            name = displayName,
            pathOrUri = uri.toString(),
            isDirectory = isDirectory,
            isSaf = true,
            sizeBytes = if (isDirectory) 0L else length(),
            lastModified = lastModified(),
            mimeType = mime,
            extension = ext,
            category = categorize(isDirectory, ext, mime),
            childCount = 0,
            isHidden = displayName.startsWith("."),
            isTrashed = false,
            canWrite = canWrite(),
        )
    }

    private fun List<BexFileNode>.sortNodes(sort: SortOption): List<BexFileNode> {
        val comparator = when (sort) {
            SortOption.NAME_ASC -> compareBy<BexFileNode> { !it.isDirectory }.thenBy(String.CASE_INSENSITIVE_ORDER) { it.name }
            SortOption.NAME_DESC -> compareBy<BexFileNode> { !it.isDirectory }.thenByDescending { it.name.lowercase(Locale.ROOT) }
            SortOption.DATE_DESC -> compareBy<BexFileNode> { !it.isDirectory }.thenByDescending { it.lastModified }
            SortOption.DATE_ASC -> compareBy<BexFileNode> { !it.isDirectory }.thenBy { it.lastModified }
            SortOption.SIZE_DESC -> compareBy<BexFileNode> { !it.isDirectory }.thenByDescending { it.sizeBytes }
            SortOption.SIZE_ASC -> compareBy<BexFileNode> { !it.isDirectory }.thenBy { it.sizeBytes }
            SortOption.TYPE_ASC -> compareBy<BexFileNode> { !it.isDirectory }.thenBy { it.category.name }.thenBy { it.extension }
        }
        return sortedWith(comparator)
    }

    private fun sanitizeName(raw: String): String {
        return raw.trim().replace(Regex("[\\\\/:*?\"<>|]"), "_")
    }

    private fun uniqueFile(dir: File, desiredName: String): File {
        var candidate = File(dir, desiredName)
        if (!candidate.exists()) return candidate
        val dotIndex = desiredName.lastIndexOf('.')
        val base = if (dotIndex > 0) desiredName.substring(0, dotIndex) else desiredName
        val ext = if (dotIndex > 0) desiredName.substring(dotIndex) else ""
        var counter = 1
        while (candidate.exists()) {
            candidate = File(dir, "${base}_(${counter})${ext}")
            counter++
        }
        return candidate
    }

    private fun InputStream.readNBytesCompat(maxBytes: Int): ByteArray {
        val buffer = ByteArray(8192)
        var total = 0
        val out = java.io.ByteArrayOutputStream()
        while (total < maxBytes) {
            val read = read(buffer, 0, minOf(buffer.size, maxBytes - total))
            if (read <= 0) break
            out.write(buffer, 0, read)
            total += read
        }
        return out.toByteArray()
    }

    companion object {
        fun guessMimeType(name: String): String {
            val ext = name.substringAfterLast('.', "").lowercase(Locale.ROOT)
            return MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext) ?: when (ext) {
                "mkv" -> "video/x-matroska"
                "flv" -> "video/x-flv"
                "flac" -> "audio/flac"
                "opus" -> "audio/opus"
                "srt" -> "application/x-subrip"
                "vtt" -> "text/vtt"
                "md", "markdown" -> "text/markdown"
                "json" -> "application/json"
                "kt", "java", "py", "js", "ts", "xml", "yml", "yaml", "toml", "sh", "sql", "csv", "log", "ini" -> "text/plain"
                "zip" -> "application/zip"
                else -> "application/octet-stream"
            }
        }

        fun categorize(isDir: Boolean, ext: String, mime: String): FileCategory {
            if (isDir) return FileCategory.ALL
            return when {
                mime.startsWith("video/") || ext in setOf("mp4", "mkv", "avi", "mov", "webm", "flv", "m4v", "3gp", "ts", "m3u8") -> FileCategory.VIDEO
                mime.startsWith("audio/") || ext in setOf("mp3", "flac", "wav", "ogg", "m4a", "aac", "opus", "wma", "aiff") -> FileCategory.AUDIO
                mime.startsWith("image/") || ext in setOf("jpg", "jpeg", "png", "webp", "gif", "bmp", "heic", "svg") -> FileCategory.IMAGE
                ext in setOf("zip", "rar", "7z", "tar", "gz", "bz2", "xz") -> FileCategory.ARCHIVE
                ext in setOf("kt", "java", "py", "js", "ts", "html", "css", "json", "xml", "yaml", "yml", "toml", "sh", "sql", "srt", "vtt", "gradle", "kts") -> FileCategory.CODE
                ext in setOf("pdf", "txt", "md", "markdown", "doc", "docx", "xls", "xlsx", "ppt", "pptx", "csv", "epub", "log", "rtf") -> FileCategory.DOCUMENT
                else -> FileCategory.OTHER
            }
        }

        fun isTextEditable(node: BexFileNode): Boolean {
            return !node.isDirectory && (
                node.category == FileCategory.CODE ||
                    node.extension in setOf("txt", "md", "markdown", "csv", "log", "rtf", "ini", "cfg", "conf", "srt", "vtt") ||
                    node.mimeType.startsWith("text/")
                )
        }
    }
}
