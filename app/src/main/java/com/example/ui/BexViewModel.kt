package com.example.ui

import android.app.Application
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.db.BexDatabase
import com.example.data.db.BookmarkEntity
import com.example.data.db.DownloadEntity
import com.example.data.db.FavoriteEntity
import com.example.data.db.MountedRootEntity
import com.example.data.db.PlaylistEntity
import com.example.data.db.PlaylistEntryEntity
import com.example.data.db.StreamBookmarkEntity
import com.example.data.model.BexFileNode
import com.example.data.model.BexMediaItem
import com.example.data.model.BexSettings
import com.example.data.model.BexTab
import com.example.data.model.BreadcrumbSegment
import com.example.data.model.ClipboardItem
import com.example.data.model.DownloadSourceItem
import com.example.data.model.DownloadSourceKind
import com.example.data.model.DuplicateGroup
import com.example.data.model.EqualizerState
import com.example.data.model.FileCategory
import com.example.data.model.FileInspectorInfo
import com.example.data.model.MediaKind
import com.example.data.model.PlayerUiState
import com.example.data.model.SortOption
import com.example.data.model.StorageRootType
import com.example.data.model.StorageStats
import com.example.data.model.TextEditorState
import com.example.data.model.ZipEntryInfo
import com.example.data.prefs.BexPreferences
import com.example.data.repository.BexDownloadRepository
import com.example.data.repository.BexFileRepository
import com.example.data.repository.BexMediaRepository
import com.example.media.BexPlayerController
import com.example.media.M3uPlaylistCodec
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import java.util.Locale

data class FilesPaneState(
    val rootType: StorageRootType = StorageRootType.WORKSPACE,
    val currentPathOrUri: String = "",
    val rootDisplayName: String = "Workspace",
    val isSaf: Boolean = false,
    val breadcrumbs: List<BreadcrumbSegment> = emptyList(),
    val items: List<BexFileNode> = emptyList(),
    val isLoading: Boolean = false,
    val searchQuery: String = "",
    val selectedCategory: FileCategory = FileCategory.ALL,
    val sortOption: SortOption = SortOption.NAME_ASC,
    val selectedIds: Set<String> = emptySet(),
    val error: String? = null,
) {
    val filteredItems: List<BexFileNode>
        get() {
            var list = items
            if (selectedCategory != FileCategory.ALL) {
                list = list.filter { it.isDirectory || it.category == selectedCategory }
            }
            if (searchQuery.isNotBlank()) {
                val q = searchQuery.trim().lowercase(Locale.ROOT)
                list = list.filter { it.name.lowercase(Locale.ROOT).contains(q) }
            }
            return list
        }
}

class BexViewModel(application: Application) : AndroidViewModel(application) {

    private val database = BexDatabase.getInstance(application)
    val fileRepo = BexFileRepository(application)
    val mediaRepo = BexMediaRepository(database.bexDao())
    val downloadRepo = BexDownloadRepository(
        dao = database.bexDao(),
        workspaceRoot = fileRepo.workspaceRoot,
        onFileCompleted = {
            refreshPane(false)
            refreshStorageStats()
            emitMessage("Download saved to Workspace")
        },
    )
    val prefs = BexPreferences(application)
    val playerController = BexPlayerController(application, mediaRepo)

    val downloads: StateFlow<List<DownloadEntity>> = downloadRepo.downloads.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList(),
    )

    private val _sourceSearchResults = MutableStateFlow<List<DownloadSourceItem>>(emptyList())
    val sourceSearchResults: StateFlow<List<DownloadSourceItem>> = _sourceSearchResults.asStateFlow()

    private val _isSearchingSources = MutableStateFlow(false)
    val isSearchingSources: StateFlow<Boolean> = _isSearchingSources.asStateFlow()

    private val _sourceSearchError = MutableStateFlow<String?>(null)
    val sourceSearchError: StateFlow<String?> = _sourceSearchError.asStateFlow()

    private val _prefilledDownloadUrl = MutableStateFlow<String?>(null)
    val prefilledDownloadUrl: StateFlow<String?> = _prefilledDownloadUrl.asStateFlow()

    val settings: StateFlow<BexSettings> = prefs.settingsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = BexSettings(),
    )

    val recentMedia: StateFlow<List<BexMediaItem>> = mediaRepo.recentMedia.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList(),
    )

    val favorites: StateFlow<List<FavoriteEntity>> = mediaRepo.favorites.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList(),
    )

    val playlists: StateFlow<List<PlaylistEntity>> = mediaRepo.playlists.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList(),
    )

    val playlistEntries: StateFlow<List<PlaylistEntryEntity>> = mediaRepo.allPlaylistEntries.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList(),
    )

    val bookmarks: StateFlow<List<BookmarkEntity>> = mediaRepo.allBookmarks.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList(),
    )

    val mountedRoots: StateFlow<List<MountedRootEntity>> = mediaRepo.mountedRoots.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList(),
    )

    val streamBookmarks: StateFlow<List<StreamBookmarkEntity>> = mediaRepo.streamBookmarks.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList(),
    )

    val playerState: StateFlow<PlayerUiState> = playerController.playerState
    val eqState: StateFlow<EqualizerState> = playerController.eqState

    private val _activeTab = MutableStateFlow(BexTab.HOME)
    val activeTab: StateFlow<BexTab> = _activeTab.asStateFlow()

    private val _primaryPane = MutableStateFlow(
        FilesPaneState(
            rootType = StorageRootType.WORKSPACE,
            currentPathOrUri = fileRepo.workspaceRoot.absolutePath,
            rootDisplayName = "Bex Workspace",
            breadcrumbs = listOf(BreadcrumbSegment("Workspace", fileRepo.workspaceRoot.absolutePath, false)),
        )
    )
    val primaryPane: StateFlow<FilesPaneState> = _primaryPane.asStateFlow()

    private val _secondaryPane = MutableStateFlow(
        FilesPaneState(
            rootType = StorageRootType.WORKSPACE,
            currentPathOrUri = File(fileRepo.workspaceRoot, "Downloads").absolutePath,
            rootDisplayName = "Downloads",
            breadcrumbs = listOf(
                BreadcrumbSegment("Workspace", fileRepo.workspaceRoot.absolutePath, false),
                BreadcrumbSegment("Downloads", File(fileRepo.workspaceRoot, "Downloads").absolutePath, false),
            ),
        )
    )
    val secondaryPane: StateFlow<FilesPaneState> = _secondaryPane.asStateFlow()

    private val _dualPaneEnabled = MutableStateFlow(false)
    val dualPaneEnabled: StateFlow<Boolean> = _dualPaneEnabled.asStateFlow()

    private val _clipboard = MutableStateFlow<ClipboardItem?>(null)
    val clipboard: StateFlow<ClipboardItem?> = _clipboard.asStateFlow()

    private val _storageStats = MutableStateFlow(StorageStats(isScanning = true))
    val storageStats: StateFlow<StorageStats> = _storageStats.asStateFlow()

    private val _duplicates = MutableStateFlow<List<DuplicateGroup>>(emptyList())
    val duplicates: StateFlow<List<DuplicateGroup>> = _duplicates.asStateFlow()

    private val _isScanningDuplicates = MutableStateFlow(false)
    val isScanningDuplicates: StateFlow<Boolean> = _isScanningDuplicates.asStateFlow()

    private val _inspectorInfo = MutableStateFlow<FileInspectorInfo?>(null)
    val inspectorInfo: StateFlow<FileInspectorInfo?> = _inspectorInfo.asStateFlow()

    private val _editorState = MutableStateFlow<TextEditorState?>(null)
    val editorState: StateFlow<TextEditorState?> = _editorState.asStateFlow()

    private val _imageViewerNode = MutableStateFlow<BexFileNode?>(null)
    val imageViewerNode: StateFlow<BexFileNode?> = _imageViewerNode.asStateFlow()

    private val _zipPreview = MutableStateFlow<Pair<BexFileNode, List<ZipEntryInfo>>?>(null)
    val zipPreview: StateFlow<Pair<BexFileNode, List<ZipEntryInfo>>?> = _zipPreview.asStateFlow()

    private val _workspaceRecents = MutableStateFlow<List<BexFileNode>>(emptyList())
    val workspaceRecents: StateFlow<List<BexFileNode>> = _workspaceRecents.asStateFlow()

    private val _snackbarMessage = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val snackbarMessage = _snackbarMessage.asSharedFlow()

    private val _pendingShareIntent = MutableSharedFlow<Intent>(extraBufferCapacity = 2)
    val pendingShareIntent = _pendingShareIntent.asSharedFlow()

    init {
        refreshPane(isSecondary = false)
        refreshPane(isSecondary = true)
        refreshStorageStats()
    }

    fun selectTab(tab: BexTab) {
        _activeTab.value = tab
        if (tab == BexTab.TOOLS) refreshStorageStats()
    }

    fun toggleDualPane() {
        _dualPaneEnabled.value = !_dualPaneEnabled.value
        if (_dualPaneEnabled.value) refreshPane(isSecondary = true)
    }

    fun emitMessage(msg: String) {
        _snackbarMessage.tryEmit(msg)
    }

    // ---- File Navigation ----

    fun openWorkspaceRoot(isSecondary: Boolean = false) {
        val stateFlow = if (isSecondary) _secondaryPane else _primaryPane
        val path = fileRepo.workspaceRoot.absolutePath
        stateFlow.update {
            it.copy(
                rootType = StorageRootType.WORKSPACE,
                currentPathOrUri = path,
                rootDisplayName = "Bex Workspace",
                isSaf = false,
                breadcrumbs = listOf(BreadcrumbSegment("Workspace", path, false)),
                selectedIds = emptySet(),
                searchQuery = "",
                selectedCategory = FileCategory.ALL,
            )
        }
        refreshPane(isSecondary)
    }

    fun openTrashRoot(isSecondary: Boolean = false) {
        val stateFlow = if (isSecondary) _secondaryPane else _primaryPane
        val path = fileRepo.trashRoot.absolutePath
        stateFlow.update {
            it.copy(
                rootType = StorageRootType.TRASH,
                currentPathOrUri = path,
                rootDisplayName = "Recycle Bin",
                isSaf = false,
                breadcrumbs = listOf(BreadcrumbSegment("Recycle Bin", path, false)),
                selectedIds = emptySet(),
                searchQuery = "",
                selectedCategory = FileCategory.ALL,
            )
        }
        refreshPane(isSecondary)
    }

    fun openMountedRoot(root: MountedRootEntity, isSecondary: Boolean = false) {
        val stateFlow = if (isSecondary) _secondaryPane else _primaryPane
        stateFlow.update {
            it.copy(
                rootType = StorageRootType.SAF_TREE,
                currentPathOrUri = root.treeUri,
                rootDisplayName = root.displayName,
                isSaf = true,
                breadcrumbs = listOf(BreadcrumbSegment(root.displayName, root.treeUri, true)),
                selectedIds = emptySet(),
                searchQuery = "",
                selectedCategory = FileCategory.ALL,
            )
        }
        refreshPane(isSecondary)
    }

    fun openFolder(node: BexFileNode, isSecondary: Boolean = false) {
        if (!node.isDirectory) return
        val stateFlow = if (isSecondary) _secondaryPane else _primaryPane
        val newCrumb = BreadcrumbSegment(node.name, node.pathOrUri, node.isSaf)
        stateFlow.update { state ->
            val existingIdx = state.breadcrumbs.indexOfFirst { it.pathOrUri == node.pathOrUri }
            val updatedCrumbs = if (existingIdx >= 0) {
                state.breadcrumbs.take(existingIdx + 1)
            } else {
                state.breadcrumbs + newCrumb
            }
            state.copy(
                currentPathOrUri = node.pathOrUri,
                isSaf = node.isSaf,
                breadcrumbs = updatedCrumbs,
                selectedIds = emptySet(),
                searchQuery = "",
            )
        }
        refreshPane(isSecondary)
    }

    fun navigateToBreadcrumb(segment: BreadcrumbSegment, isSecondary: Boolean = false) {
        val stateFlow = if (isSecondary) _secondaryPane else _primaryPane
        stateFlow.update { state ->
            val idx = state.breadcrumbs.indexOfFirst { it.pathOrUri == segment.pathOrUri }
            val updated = if (idx >= 0) state.breadcrumbs.take(idx + 1) else listOf(segment)
            state.copy(
                currentPathOrUri = segment.pathOrUri,
                isSaf = segment.isSaf,
                breadcrumbs = updated,
                selectedIds = emptySet(),
            )
        }
        refreshPane(isSecondary)
    }

    fun navigateUp(isSecondary: Boolean = false): Boolean {
        val stateFlow = if (isSecondary) _secondaryPane else _primaryPane
        val crumbs = stateFlow.value.breadcrumbs
        if (crumbs.size <= 1) return false
        navigateToBreadcrumb(crumbs[crumbs.size - 2], isSecondary)
        return true
    }

    fun refreshPane(isSecondary: Boolean = false) {
        val stateFlow = if (isSecondary) _secondaryPane else _primaryPane
        val snapshot = stateFlow.value
        val showHidden = settings.value.showHiddenFiles
        viewModelScope.launch {
            stateFlow.update { it.copy(isLoading = true, error = null) }
            val items = runCatching {
                if (snapshot.isSaf) {
                    fileRepo.listSafDirectory(snapshot.currentPathOrUri, showHidden, snapshot.sortOption)
                } else {
                    fileRepo.listWorkspaceDirectory(
                        dir = File(snapshot.currentPathOrUri),
                        showHidden = showHidden,
                        sort = snapshot.sortOption,
                        isTrash = snapshot.rootType == StorageRootType.TRASH,
                    )
                }
            }.getOrElse { err ->
                stateFlow.update { it.copy(isLoading = false, error = err.localizedMessage ?: "Failed to load folder") }
                return@launch
            }
            stateFlow.update { it.copy(items = items, isLoading = false) }
        }
    }

    fun setSearchQuery(query: String, isSecondary: Boolean = false) {
        val stateFlow = if (isSecondary) _secondaryPane else _primaryPane
        stateFlow.update { it.copy(searchQuery = query) }
    }

    fun setCategoryFilter(category: FileCategory, isSecondary: Boolean = false) {
        val stateFlow = if (isSecondary) _secondaryPane else _primaryPane
        stateFlow.update { it.copy(selectedCategory = category) }
    }

    fun setSortOption(sort: SortOption, isSecondary: Boolean = false) {
        val stateFlow = if (isSecondary) _secondaryPane else _primaryPane
        stateFlow.update { it.copy(sortOption = sort) }
        refreshPane(isSecondary)
    }

    fun toggleSelection(nodeId: String, isSecondary: Boolean = false) {
        val stateFlow = if (isSecondary) _secondaryPane else _primaryPane
        stateFlow.update { state ->
            val updated = if (nodeId in state.selectedIds) state.selectedIds - nodeId else state.selectedIds + nodeId
            state.copy(selectedIds = updated)
        }
    }

    fun selectAll(isSecondary: Boolean = false) {
        val stateFlow = if (isSecondary) _secondaryPane else _primaryPane
        stateFlow.update { state ->
            val allIds = state.filteredItems.map { it.id }.toSet()
            state.copy(selectedIds = if (state.selectedIds.size == allIds.size) emptySet() else allIds)
        }
    }

    fun clearSelection(isSecondary: Boolean = false) {
        val stateFlow = if (isSecondary) _secondaryPane else _primaryPane
        stateFlow.update { it.copy(selectedIds = emptySet()) }
    }

    // ---- File Actions ----

    fun handleNodeTap(node: BexFileNode, isSecondary: Boolean = false) {
        val state = (if (isSecondary) _secondaryPane else _primaryPane).value
        if (state.selectedIds.isNotEmpty()) {
            toggleSelection(node.id, isSecondary)
            return
        }
        when {
            node.isDirectory -> openFolder(node, isSecondary)
            node.category == FileCategory.VIDEO || node.category == FileCategory.AUDIO -> {
                val queue = state.filteredItems
                    .filter { !it.isDirectory && (it.category == FileCategory.VIDEO || it.category == FileCategory.AUDIO) }
                    .map { fileRepo.nodeToMediaItem(it) }
                val item = fileRepo.nodeToMediaItem(node)
                playerController.playItem(item, queue, settings.value.resumePlayback, openOverlay = true)
            }
            node.category == FileCategory.IMAGE -> _imageViewerNode.value = node
            node.extension == "zip" -> openZipInspector(node)
            BexFileRepository.isTextEditable(node) -> openTextEditor(node)
            else -> inspectNode(node)
        }
    }

    fun createFolder(name: String, isSecondary: Boolean = false) {
        val state = (if (isSecondary) _secondaryPane else _primaryPane).value
        viewModelScope.launch {
            fileRepo.createFolder(state.currentPathOrUri, state.isSaf, name)
                .onSuccess {
                    emitMessage("Created folder \"$name\"")
                    refreshPane(isSecondary)
                    refreshStorageStats()
                }
                .onFailure { emitMessage(it.localizedMessage ?: "Failed to create folder") }
        }
    }

    fun createTextFile(name: String, content: String = "", isSecondary: Boolean = false) {
        val state = (if (isSecondary) _secondaryPane else _primaryPane).value
        viewModelScope.launch {
            fileRepo.createTextFile(state.currentPathOrUri, state.isSaf, name, content)
                .onSuccess { node ->
                    emitMessage("Created \"${node.name}\"")
                    refreshPane(isSecondary)
                    refreshStorageStats()
                    openTextEditor(node)
                }
                .onFailure { emitMessage(it.localizedMessage ?: "Failed to create file") }
        }
    }

    fun openTextEditor(node: BexFileNode) {
        viewModelScope.launch {
            fileRepo.readTextFile(node)
                .onSuccess { text ->
                    _editorState.value = TextEditorState(node = node, content = text, originalContent = text)
                }
                .onFailure { emitMessage(it.localizedMessage ?: "Unable to read file") }
        }
    }

    fun updateEditorContent(text: String) {
        _editorState.update { it?.copy(content = text) }
    }

    fun saveEditorContent() {
        val current = _editorState.value ?: return
        viewModelScope.launch {
            _editorState.update { it?.copy(isSaving = true) }
            fileRepo.writeTextFile(current.node, current.content)
                .onSuccess {
                    _editorState.update { it?.copy(originalContent = current.content, isSaving = false) }
                    emitMessage("Saved ${current.node.name}")
                    refreshPane(false)
                    refreshStorageStats()
                }
                .onFailure {
                    _editorState.update { it?.copy(isSaving = false) }
                    emitMessage(it.localizedMessage ?: "Save failed")
                }
        }
    }

    fun closeTextEditor() {
        _editorState.value = null
    }

    fun closeImageViewer() {
        _imageViewerNode.value = null
    }

    fun renameNode(node: BexFileNode, newName: String, isSecondary: Boolean = false) {
        viewModelScope.launch {
            fileRepo.rename(node, newName)
                .onSuccess {
                    emitMessage("Renamed to \"$newName\"")
                    refreshPane(isSecondary)
                }
                .onFailure { emitMessage(it.localizedMessage ?: "Rename failed") }
        }
    }

    fun deleteNodes(nodes: List<BexFileNode>, permanent: Boolean = false, isSecondary: Boolean = false) {
        viewModelScope.launch {
            var count = 0
            nodes.forEach { node ->
                val result = if (permanent || node.isTrashed) {
                    fileRepo.deletePermanently(node)
                } else {
                    fileRepo.moveToTrash(node)
                }
                if (result.isSuccess) count++
            }
            clearSelection(isSecondary)
            refreshPane(false)
            if (_dualPaneEnabled.value) refreshPane(true)
            refreshStorageStats()
            val verb = if (permanent || nodes.any { it.isTrashed || it.isSaf }) "Deleted" else "Moved to Recycle Bin"
            emitMessage("$verb: $count item${if (count == 1) "" else "s"}")
        }
    }

    fun restoreNode(node: BexFileNode, isSecondary: Boolean = false) {
        viewModelScope.launch {
            fileRepo.restoreFromTrash(node)
                .onSuccess {
                    emitMessage("Restored \"${node.name}\" to Downloads")
                    refreshPane(isSecondary)
                    refreshStorageStats()
                }
                .onFailure { emitMessage(it.localizedMessage ?: "Restore failed") }
        }
    }

    fun emptyTrash() {
        viewModelScope.launch {
            fileRepo.emptyTrash()
                .onSuccess { count ->
                    emitMessage("Cleared $count item${if (count == 1) "" else "s"} from Recycle Bin")
                    refreshPane(false)
                    refreshStorageStats()
                }
                .onFailure { emitMessage(it.localizedMessage ?: "Failed to empty Recycle Bin") }
        }
    }

    fun copyToClipboard(nodes: List<BexFileNode>, isMove: Boolean, isSecondary: Boolean = false) {
        _clipboard.value = ClipboardItem(nodes = nodes, isMove = isMove)
        clearSelection(isSecondary)
        emitMessage("${if (isMove) "Ready to move" else "Copied"} ${nodes.size} item${if (nodes.size == 1) "" else "s"}")
    }

    fun clearClipboard() {
        _clipboard.value = null
    }

    fun pasteClipboard(isSecondary: Boolean = false) {
        val clip = _clipboard.value ?: return
        val destPane = (if (isSecondary) _secondaryPane else _primaryPane).value
        if (destPane.isSaf || destPane.rootType == StorageRootType.TRASH) {
            emitMessage("Switch to a Workspace folder to paste items")
            return
        }
        viewModelScope.launch {
            fileRepo.copyOrMoveToWorkspace(clip.nodes, destPane.currentPathOrUri, clip.isMove)
                .onSuccess { count ->
                    _clipboard.value = null
                    refreshPane(false)
                    refreshPane(true)
                    refreshStorageStats()
                    emitMessage("${if (clip.isMove) "Moved" else "Copied"} $count item${if (count == 1) "" else "s"}")
                }
                .onFailure { emitMessage(it.localizedMessage ?: "Paste failed") }
        }
    }

    fun compressNodes(nodes: List<BexFileNode>, zipName: String, isSecondary: Boolean = false) {
        val pane = (if (isSecondary) _secondaryPane else _primaryPane).value
        val targetDir = if (pane.isSaf || pane.rootType == StorageRootType.TRASH) {
            File(fileRepo.workspaceRoot, "Archives").absolutePath
        } else {
            pane.currentPathOrUri
        }
        viewModelScope.launch {
            fileRepo.compressToZip(nodes, targetDir, zipName)
                .onSuccess { file ->
                    clearSelection(isSecondary)
                    refreshPane(false)
                    refreshStorageStats()
                    emitMessage("Created archive ${file.name}")
                }
                .onFailure { emitMessage(it.localizedMessage ?: "Compression failed") }
        }
    }

    fun openZipInspector(node: BexFileNode) {
        viewModelScope.launch {
            fileRepo.inspectZip(node)
                .onSuccess { entries -> _zipPreview.value = node to entries }
                .onFailure { emitMessage(it.localizedMessage ?: "Could not open ZIP archive") }
        }
    }

    fun closeZipInspector() {
        _zipPreview.value = null
    }

    fun extractZip(node: BexFileNode, isSecondary: Boolean = false) {
        val pane = (if (isSecondary) _secondaryPane else _primaryPane).value
        val targetDir = if (pane.isSaf || pane.rootType == StorageRootType.TRASH) {
            fileRepo.workspaceRoot
        } else {
            File(pane.currentPathOrUri)
        }
        viewModelScope.launch {
            fileRepo.extractZip(node, targetDir)
                .onSuccess { dir ->
                    _zipPreview.value = null
                    refreshPane(isSecondary)
                    refreshStorageStats()
                    emitMessage("Extracted to \"${dir.name}\"")
                }
                .onFailure { emitMessage(it.localizedMessage ?: "Extraction failed") }
        }
    }

    fun inspectNode(node: BexFileNode) {
        _inspectorInfo.value = FileInspectorInfo(node = node, isComputingHashes = !node.isDirectory)
        viewModelScope.launch {
            val info = fileRepo.inspectFile(node)
            _inspectorInfo.value = info
        }
    }

    fun closeInspector() {
        _inspectorInfo.value = null
    }

    fun shareNodes(nodes: List<BexFileNode>) {
        val filesOnly = nodes.filter { !it.isDirectory }
        if (filesOnly.isEmpty()) {
            emitMessage("Select at least one file to share")
            return
        }
        runCatching {
            val intent = fileRepo.createShareIntent(filesOnly) ?: return
            _pendingShareIntent.tryEmit(Intent.createChooser(intent, "Share via"))
        }.onFailure {
            emitMessage("Unable to share selected file(s)")
        }
    }

    // ---- External System Pickers Integration ----

    fun handlePickedMediaUris(uris: List<Uri>) {
        if (uris.isEmpty()) return
        val mediaItems = uris.map { fileRepo.uriToMediaItem(it) }
        val playable = mediaItems.filter { it.kind != MediaKind.IMAGE }
        if (playable.isNotEmpty()) {
            playerController.playItem(playable.first(), playable, settings.value.resumePlayback, openOverlay = true)
            emitMessage("Loaded ${playable.size} media item${if (playable.size == 1) "" else "s"}")
        } else {
            val first = mediaItems.first()
            _imageViewerNode.value = BexFileNode(
                id = first.uri,
                name = first.title,
                pathOrUri = first.uri,
                isDirectory = false,
                isSaf = true,
                sizeBytes = first.sizeBytes,
                lastModified = System.currentTimeMillis(),
                mimeType = first.mimeType,
                extension = first.title.substringAfterLast('.', ""),
                category = FileCategory.IMAGE,
            )
        }
    }

    fun handleImportedFileUris(uris: List<Uri>, isSecondary: Boolean = false) {
        if (uris.isEmpty()) return
        val pane = (if (isSecondary) _secondaryPane else _primaryPane).value
        val destDir = if (pane.isSaf || pane.rootType == StorageRootType.TRASH) {
            File(fileRepo.workspaceRoot, "Downloads").absolutePath
        } else {
            pane.currentPathOrUri
        }
        viewModelScope.launch {
            fileRepo.importUrisToWorkspace(uris, destDir)
                .onSuccess { count ->
                    emitMessage("Imported $count file${if (count == 1) "" else "s"} into workspace")
                    refreshPane(false)
                    refreshStorageStats()
                }
                .onFailure { emitMessage(it.localizedMessage ?: "Import failed") }
        }
    }

    fun handleMountedTreeUri(uri: Uri, displayName: String) {
        viewModelScope.launch {
            mediaRepo.addMountedRoot(uri.toString(), displayName)
            openMountedRoot(MountedRootEntity(uri.toString(), displayName), isSecondary = false)
            _activeTab.value = BexTab.FILES
            emitMessage("Mounted \"$displayName\"")
        }
    }

    fun unmountRoot(treeUri: String) {
        viewModelScope.launch {
            mediaRepo.removeMountedRoot(treeUri)
            if (_primaryPane.value.currentPathOrUri == treeUri) {
                openWorkspaceRoot(false)
            }
            emitMessage("Unmounted folder")
        }
    }

    fun handleSubtitleUri(uri: Uri) {
        viewModelScope.launch {
            val name = fileRepo.queryDisplayName(uri) ?: "subtitles.srt"
            val dummyNode = BexFileNode(
                id = uri.toString(),
                name = name,
                pathOrUri = uri.toString(),
                isDirectory = false,
                isSaf = true,
                sizeBytes = 0L,
                lastModified = 0L,
                mimeType = "text/plain",
                extension = name.substringAfterLast('.', "srt"),
                category = FileCategory.CODE,
            )
            fileRepo.readTextFile(dummyNode)
                .onSuccess { text ->
                    playerController.loadSubtitles(name, text)
                    emitMessage("Loaded subtitles: $name")
                }
                .onFailure { emitMessage("Could not load subtitle file") }
        }
    }

    fun playStreamUrl(url: String, title: String = "", saveBookmark: Boolean = true) {
        val cleanUrl = url.trim()
        if (!cleanUrl.startsWith("http://") && !cleanUrl.startsWith("https://")) {
            emitMessage("Enter a valid http:// or https:// stream URL")
            return
        }
        val kind = when {
            cleanUrl.endsWith(".mp3", true) || cleanUrl.endsWith(".flac", true) ||
                cleanUrl.endsWith(".ogg", true) || cleanUrl.endsWith(".wav", true) ||
                cleanUrl.endsWith(".m4a", true) -> MediaKind.AUDIO
            cleanUrl.contains(".m3u8", true) || cleanUrl.contains(".mpd", true) -> MediaKind.STREAM
            else -> MediaKind.VIDEO
        }
        val displayTitle = title.trim().ifEmpty { cleanUrl.substringAfterLast('/').substringBefore('?').ifEmpty { "Network Stream" } }
        val item = BexMediaItem(
            uri = cleanUrl,
            title = displayTitle,
            subtitle = "Network Stream • ${kind.name}",
            kind = kind,
            isRemoteStream = true,
        )
        if (saveBookmark) {
            viewModelScope.launch {
                mediaRepo.addStreamBookmark(cleanUrl, displayTitle, "Custom Stream", kind)
            }
        }
        playerController.playItem(item, listOf(item), resumeIfAvailable = false, openOverlay = true)
    }

    fun deleteStreamBookmark(url: String) {
        viewModelScope.launch { mediaRepo.deleteStreamBookmark(url) }
    }

    fun removeRecentMedia(uri: String) {
        viewModelScope.launch { mediaRepo.removeRecent(uri) }
    }

    // ---- Downloads & Open Source Search ----

    fun setPrefilledDownloadUrl(url: String) {
        val extracted = Regex("""https?://\S+""").find(url)?.value ?: return
        _prefilledDownloadUrl.value = extracted
        _activeTab.value = BexTab.DOWNLOADS
    }

    fun consumePrefilledDownloadUrl() {
        _prefilledDownloadUrl.value = null
    }

    fun startDirectDownload(url: String, title: String = "", kind: MediaKind? = null, sourceLabel: String = "Direct Link") {
        val clean = url.trim()
        if (!clean.startsWith("http://") && !clean.startsWith("https://")) {
            emitMessage("Enter a valid http:// or https:// media URL")
            return
        }
        downloadRepo.enqueueDownload(clean, title, kind, sourceLabel)
        emitMessage("Added to download queue")
    }

    fun downloadCurrentStream() {
        val item = playerState.value.currentItem ?: return
        if (!item.isRemoteStream || !item.uri.startsWith("http")) {
            emitMessage("Current item is already stored locally")
            return
        }
        val kind = if (item.kind == MediaKind.AUDIO) MediaKind.AUDIO else MediaKind.VIDEO
        downloadRepo.enqueueDownload(item.uri, item.title, kind, "From Player")
        emitMessage("Saving \"${item.title}\" to ${if (kind == MediaKind.AUDIO) "Music" else "Videos"}")
    }

    fun searchDownloadSources(query: String, kind: DownloadSourceKind) {
        viewModelScope.launch {
            _isSearchingSources.value = true
            _sourceSearchError.value = null
            _sourceSearchResults.value = emptyList()
            val archive = downloadRepo.searchInternetArchive(query, kind)
            val commons = downloadRepo.searchWikimediaCommons(query, kind)
            val audius = if (kind == DownloadSourceKind.ALL || kind == DownloadSourceKind.MUSIC) downloadRepo.searchAudiusTracks(query) else Result.success(emptyList())
            val merged = (audius.getOrNull().orEmpty() + archive.getOrNull().orEmpty() + commons.getOrNull().orEmpty())
                .distinctBy { it.downloadUrl.ifBlank { it.id } }
                .sortedBy { it.title.lowercase(Locale.ROOT) }
            _sourceSearchResults.value = merged
            if (merged.isEmpty()) {
                val errors = listOfNotNull(audius.exceptionOrNull()?.localizedMessage, archive.exceptionOrNull()?.localizedMessage, commons.exceptionOrNull()?.localizedMessage)
                _sourceSearchError.value = if (errors.isNotEmpty()) {
                    "Catalogues could not be reached. Check your connection and try again."
                } else {
                    "No downloadable matches found. Try a broader search or another category."
                }
            }
            _isSearchingSources.value = false
        }
    }

    fun openMusicSource(source: String, query: String) {
        val cleanQuery = query.trim()
        if (cleanQuery.isBlank()) {
            emitMessage("Enter a song, artist or album to search")
            return
        }
        val q = Uri.encode(cleanQuery)
        val app = getApplication<Application>()
        val url = when (source.lowercase(Locale.ROOT)) {
            "youtube music" -> "https://music.youtube.com/search?q=$q"
            "youtube" -> "https://www.youtube.com/results?search_query=$q"
            "ceenaija" -> "https://www.ceenaija.com/?s=$q"
            "audius" -> "https://audius.co/search/tracks?q=$q"
            "bandcamp" -> "https://bandcamp.com/search?q=$q"
            "soundcloud" -> "https://soundcloud.com/search/sounds?q=$q"
            else -> return
        }
        val webIntent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (source.equals("YouTube Music", ignoreCase = true)) {
            // Prefer the official YouTube Music app; fall back to its official web player.
            val appIntent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
                .setPackage("com.google.android.apps.youtube.music")
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            runCatching { app.startActivity(appIntent) }
                .recoverCatching { app.startActivity(webIntent) }
                .onFailure { emitMessage("Could not open YouTube Music") }
        } else {
            runCatching { app.startActivity(webIntent) }
                .onFailure { emitMessage("Could not open $source") }
        }
    }
    fun importM3uPlaylist(content: String) {
        val items = M3uPlaylistCodec.parse(content)
        if (items.isEmpty()) {
            emitMessage("No playable entries were found in that M3U playlist")
            return
        }
        playerController.playItem(items.first(), items, resumeIfAvailable = false, openOverlay = true)
        emitMessage("Imported ${items.size} playlist item${if (items.size == 1) "" else "s"}")
    }

    fun exportM3uPlaylist(): String {
        val queue = playerState.value.queue
        if (queue.isEmpty()) {
            emitMessage("Add media to the playback queue before exporting")
            return ""
        }
        return M3uPlaylistCodec.export(queue)
    }

    fun loadPodcastFeed(feedUrl: String) {
        viewModelScope.launch {
            _isSearchingSources.value = true
            _sourceSearchError.value = null
            downloadRepo.fetchPodcastFeed(feedUrl)
                .onSuccess { list -> _sourceSearchResults.value = list }
                .onFailure { err -> _sourceSearchError.value = err.localizedMessage ?: "Could not load RSS feed" }
            _isSearchingSources.value = false
        }
    }

    fun downloadSourceItem(item: DownloadSourceItem) {
        if (item.downloadUrl.startsWith("http")) {
            downloadRepo.enqueueDownload(item.downloadUrl, item.title, item.kind, item.sourceLabel)
            emitMessage("Downloading \"${item.title}\"")
            return
        }
        val identifier = item.archiveIdentifier ?: return
        viewModelScope.launch {
            emitMessage("Resolving download link…")
            downloadRepo.resolveArchiveItemUrl(identifier, item.kind == MediaKind.VIDEO)
                .onSuccess { (url, _) ->
                    downloadRepo.enqueueDownload(url, item.title, item.kind, item.sourceLabel)
                    emitMessage("Downloading \"${item.title}\"")
                }
                .onFailure { err -> emitMessage(err.localizedMessage ?: "Could not resolve file URL") }
        }
    }

    fun streamSourceItem(item: DownloadSourceItem) {
        if (item.downloadUrl.startsWith("http")) {
            playStreamUrl(item.downloadUrl, item.title, saveBookmark = false)
            return
        }
        val identifier = item.archiveIdentifier ?: return
        viewModelScope.launch {
            emitMessage("Opening stream…")
            downloadRepo.resolveArchiveItemUrl(identifier, item.kind == MediaKind.VIDEO)
                .onSuccess { (url, _) -> playStreamUrl(url, item.title, saveBookmark = false) }
                .onFailure { err -> emitMessage(err.localizedMessage ?: "Could not open stream") }
        }
    }

    fun playCompletedDownload(entity: DownloadEntity) {
        val file = File(entity.localPath)
        if (!file.exists()) {
            emitMessage("File not found on disk")
            return
        }
        val kind = if (entity.kind == "AUDIO") MediaKind.AUDIO else MediaKind.VIDEO
        val mediaItem = BexMediaItem(
            uri = Uri.fromFile(file).toString(),
            title = entity.title,
            subtitle = "Offline • ${if (kind == MediaKind.AUDIO) "Music" else "Videos"}",
            kind = kind,
            sizeBytes = file.length(),
            isRemoteStream = false,
        )
        playerController.playItem(mediaItem, listOf(mediaItem), settings.value.resumePlayback, openOverlay = true)
    }

    fun retryDownload(entity: DownloadEntity) = downloadRepo.retryDownload(entity)
    fun cancelDownload(id: String) = downloadRepo.cancelDownload(id)
    fun deleteDownload(entity: DownloadEntity, deleteFile: Boolean) {
        downloadRepo.deleteDownload(entity, deleteFile)
        refreshPane(false)
        refreshStorageStats()
    }
    fun clearFinishedDownloads() = downloadRepo.clearFinished()

    fun openDownloadsFolder() {
        val dlDir = File(fileRepo.workspaceRoot, "Downloads").apply { mkdirs() }
        _primaryPane.update {
            it.copy(
                rootType = StorageRootType.WORKSPACE,
                currentPathOrUri = fileRepo.workspaceRoot.absolutePath,
                isSaf = false,
                breadcrumbs = listOf(BreadcrumbSegment("Workspace", fileRepo.workspaceRoot.absolutePath, false)),
                selectedIds = emptySet(),
            )
        }
        _activeTab.value = BexTab.FILES
        refreshPane(false)
    }

    // ---- Favorites, Playlists & Bookmarks ----

    fun toggleFavoriteMedia(item: BexMediaItem) {
        val isFav = favorites.value.any { it.uri == item.uri }
        viewModelScope.launch {
            mediaRepo.toggleFavorite(item.uri, item.title, "MEDIA", item.mimeType, item.sizeBytes, isFav)
            emitMessage(if (isFav) "Removed from favorites" else "Added to favorites")
        }
    }

    fun toggleFavoriteFile(node: BexFileNode) {
        val isFav = favorites.value.any { it.uri == node.pathOrUri }
        viewModelScope.launch {
            mediaRepo.toggleFavorite(node.pathOrUri, node.name, "FILE", node.mimeType, node.sizeBytes, isFav)
            emitMessage(if (isFav) "Removed star" else "Starred \"${node.name}\"")
        }
    }

    fun createPlaylist(name: String) {
        if (name.isBlank()) return
        viewModelScope.launch {
            mediaRepo.createPlaylist(name)
            emitMessage("Created playlist \"$name\"")
        }
    }

    fun deletePlaylist(id: Long) {
        viewModelScope.launch { mediaRepo.deletePlaylist(id) }
    }

    fun addCurrentToPlaylist(playlistId: Long) {
        val item = playerState.value.currentItem ?: return
        viewModelScope.launch {
            mediaRepo.addToPlaylist(playlistId, item)
            emitMessage("Added to playlist")
        }
    }

    fun addBookmarkAtCurrentPosition(note: String) {
        val state = playerState.value
        val item = state.currentItem ?: return
        viewModelScope.launch {
            mediaRepo.addBookmark(item.uri, item.title, state.positionMs, note)
            emitMessage("Bookmark saved at ${formatDuration(state.positionMs)}")
        }
    }

    fun deleteBookmark(id: Long) {
        viewModelScope.launch { mediaRepo.deleteBookmark(id) }
    }

    // ---- Tools: Storage Analyzer & Duplicate Finder ----

    fun refreshStorageStats() {
        viewModelScope.launch {
            _storageStats.update { it.copy(isScanning = true) }
            val stats = fileRepo.analyzeStorage()
            _storageStats.value = stats
            _workspaceRecents.value = stats.largestFiles.sortedByDescending { it.lastModified }.take(6)
        }
    }

    fun scanDuplicates() {
        viewModelScope.launch {
            _isScanningDuplicates.value = true
            _duplicates.value = fileRepo.findDuplicates()
            _isScanningDuplicates.value = false
            val count = _duplicates.value.size
            emitMessage(if (count == 0) "No duplicate files found in Workspace" else "Found $count duplicate group${if (count == 1) "" else "s"}")
        }
    }

    fun deleteDuplicateKeepFirst(group: DuplicateGroup) {
        val extras = group.files.drop(1)
        viewModelScope.launch {
            extras.forEach { fileRepo.moveToTrash(it) }
            scanDuplicates()
            refreshStorageStats()
            refreshPane(false)
            emitMessage("Moved ${extras.size} duplicate${if (extras.size == 1) "" else "s"} to Recycle Bin")
        }
    }

    // ---- Settings ----

    fun setDarkTheme(enabled: Boolean) = viewModelScope.launch { prefs.setDarkTheme(enabled) }
    fun setShowHiddenFiles(enabled: Boolean) = viewModelScope.launch {
        prefs.setShowHiddenFiles(enabled)
        refreshPane(false)
        if (_dualPaneEnabled.value) refreshPane(true)
    }
    fun setGridView(enabled: Boolean) = viewModelScope.launch { prefs.setGridView(enabled) }
    fun setResumePlayback(enabled: Boolean) = viewModelScope.launch { prefs.setResumePlayback(enabled) }
    fun setGestureControls(enabled: Boolean) = viewModelScope.launch { prefs.setGestureControls(enabled) }
    fun setSubtitleFontSize(sizeSp: Float) = viewModelScope.launch { prefs.setSubtitleFontSize(sizeSp) }

    override fun onCleared() {
        super.onCleared()
        playerController.release()
    }
}

fun formatDuration(ms: Long): String {
    if (ms <= 0L) return "0:00"
    val totalSec = ms / 1000L
    val hours = totalSec / 3600L
    val mins = (totalSec % 3600L) / 60L
    val secs = totalSec % 60L
    return if (hours > 0L) {
        String.format(Locale.ROOT, "%d:%02d:%02d", hours, mins, secs)
    } else {
        String.format(Locale.ROOT, "%d:%02d", mins, secs)
    }
}

fun formatBytes(bytes: Long): String {
    if (bytes <= 0L) return "0 B"
    val units = arrayOf("B", "KB", "MB", "GB", "TB")
    var value = bytes.toDouble()
    var unitIdx = 0
    while (value >= 1024.0 && unitIdx < units.lastIndex) {
        value /= 1024.0
        unitIdx++
    }
    return if (unitIdx == 0) {
        "${value.toLong()} B"
    } else {
        String.format(Locale.ROOT, "%.1f %s", value, units[unitIdx])
    }
}
