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
