package com.example.ui

import android.app.Activity
import android.app.PictureInPictureParams
import android.content.Intent
import android.os.Build
import android.util.Rational
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.draw.blur
import androidx.compose.foundation.layout.height
import androidx.documentfile.provider.DocumentFile
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.BexMediaItem
import com.example.data.model.BexTab
import com.example.data.model.MediaKind
import com.example.ui.components.BexMiniPlayerBar
import com.example.ui.screens.DownloadsScreen
import com.example.ui.screens.FileInspectorDialog
import com.example.ui.screens.FilesScreen
import com.example.ui.screens.ImageViewerDialog
import com.example.ui.screens.PlayerScreen
import com.example.ui.screens.StreamUrlDialog
import com.example.ui.screens.StudioHomeScreen
import com.example.ui.screens.TextEditorDialog
import com.example.ui.screens.ToolsScreen
import com.example.ui.screens.ZipInspectorDialog

@Composable
fun BexApp(viewModel: BexViewModel) {
    val context = LocalContext.current
    val activity = context as? Activity
    val welcomePreferences = remember(context) {
        context.getSharedPreferences("bex_first_launch", android.content.Context.MODE_PRIVATE)
    }
    var showWelcome by remember {
        mutableStateOf(!welcomePreferences.getBoolean("welcome_shown", false))
    }

    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val activeTab by viewModel.activeTab.collectAsStateWithLifecycle()
    val primaryPane by viewModel.primaryPane.collectAsStateWithLifecycle()
    val secondaryPane by viewModel.secondaryPane.collectAsStateWithLifecycle()
    val dualPaneEnabled by viewModel.dualPaneEnabled.collectAsStateWithLifecycle()
    val clipboard by viewModel.clipboard.collectAsStateWithLifecycle()
    val storageStats by viewModel.storageStats.collectAsStateWithLifecycle()
    val duplicates by viewModel.duplicates.collectAsStateWithLifecycle()
    val isScanningDuplicates by viewModel.isScanningDuplicates.collectAsStateWithLifecycle()
    val recentMedia by viewModel.recentMedia.collectAsStateWithLifecycle()
    val favorites by viewModel.favorites.collectAsStateWithLifecycle()
    val playlists by viewModel.playlists.collectAsStateWithLifecycle()
    val playlistEntries by viewModel.playlistEntries.collectAsStateWithLifecycle()
    val bookmarks by viewModel.bookmarks.collectAsStateWithLifecycle()
    val mountedRoots by viewModel.mountedRoots.collectAsStateWithLifecycle()
    val streamBookmarks by viewModel.streamBookmarks.collectAsStateWithLifecycle()
    val playerState by viewModel.playerState.collectAsStateWithLifecycle()
    val connectedPlayer by viewModel.playerController.connectedPlayer.collectAsStateWithLifecycle()
    val eqState by viewModel.eqState.collectAsStateWithLifecycle()
    val inspectorInfo by viewModel.inspectorInfo.collectAsStateWithLifecycle()
    val editorState by viewModel.editorState.collectAsStateWithLifecycle()
    val imageViewerNode by viewModel.imageViewerNode.collectAsStateWithLifecycle()
    val zipPreview by viewModel.zipPreview.collectAsStateWithLifecycle()
    val downloads by viewModel.downloads.collectAsStateWithLifecycle()
    val sourceSearchResults by viewModel.sourceSearchResults.collectAsStateWithLifecycle()
    val isSearchingSources by viewModel.isSearchingSources.collectAsStateWithLifecycle()
    val sourceSearchError by viewModel.sourceSearchError.collectAsStateWithLifecycle()
    val prefilledDownloadUrl by viewModel.prefilledDownloadUrl.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    var showStreamDialog by remember { mutableStateOf(false) }
    var importTargetSecondary by remember { mutableStateOf(false) }
    var pendingM3uExport by remember { mutableStateOf("") }
    var showMoreMenu by remember { mutableStateOf(false) }
    val primaryTabs = remember { listOf(BexTab.HOME, BexTab.FILES, BexTab.PLAYER) }

    LaunchedEffect(Unit) {
        viewModel.snackbarMessage.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    LaunchedEffect(Unit) {
        viewModel.pendingShareIntent.collect { intent ->
            runCatching { context.startActivity(intent) }
        }
    }

    // Zero-permission Android Photo Picker (Google Play Policy compliant)
    val galleryPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 25),
    ) { uris ->
        if (uris.isNotEmpty()) viewModel.handlePickedMediaUris(uris)
    }

    // Zero-permission SAF Open Media Document
    val openMediaLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments(),
    ) { uris ->
        if (uris.isNotEmpty()) viewModel.handlePickedMediaUris(uris)
    }

    // Zero-permission SAF Import Files into Workspace
    val importFilesLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments(),
    ) { uris ->
        if (uris.isNotEmpty()) viewModel.handleImportedFileUris(uris, importTargetSecondary)
    }

    // Zero-permission SAF Mount Folder Tree
    val mountFolderLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree(),
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
                )
            }
            val displayName = DocumentFile.fromTreeUri(context, uri)?.name ?: "Mounted Folder"
            viewModel.handleMountedTreeUri(uri, displayName)
        }
    }

    // Subtitle .srt / .vtt picker
    val subtitlePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) viewModel.handleSubtitleUri(uri)
    }

    val m3uImportPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                    ?: error("Unable to read playlist file")
            }.onSuccess(viewModel::importM3uPlaylist)
                .onFailure { viewModel.emitMessage(it.localizedMessage ?: "Could not import playlist") }
        }
    }

    val m3uExportPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("audio/x-mpegurl"),
    ) { uri ->
        if (uri != null && pendingM3uExport.isNotBlank()) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { it.write(pendingM3uExport) }
                    ?: error("Unable to write playlist file")
            }.onSuccess { viewModel.emitMessage("M3U playlist exported") }
                .onFailure { viewModel.emitMessage(it.localizedMessage ?: "Could not export playlist") }
            pendingM3uExport = ""
        }
    }

    val enterPip: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && activity != null) {
            val w = playerState.videoWidth.takeIf { it > 0 } ?: 16
            val h = playerState.videoHeight.takeIf { it > 0 } ?: 9
            val ratio = Rational(w.coerceIn(1, 239), h.coerceIn(1, 239))
            runCatching {
                activity.enterPictureInPictureMode(
                    PictureInPictureParams.Builder()
                        .setAspectRatio(ratio)
                        .build()
                )
            }
        }
    }

    // Handle back button cleanly across overlay player, folder hierarchy, and tabs
    BackHandler(enabled = playerState.isFullscreenOverlayVisible || (activeTab == BexTab.FILES && primaryPane.breadcrumbs.size > 1) || activeTab != BexTab.HOME) {
        when {
            playerState.isFullscreenOverlayVisible -> viewModel.playerController.setOverlayVisible(false)
            activeTab == BexTab.FILES && viewModel.navigateUp(false) -> Unit
            activeTab != BexTab.HOME -> viewModel.selectTab(BexTab.HOME)
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWideScreen = maxWidth >= 700.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (!isWideScreen && !playerState.isInPipMode && !playerState.isFullscreenOverlayVisible) {
                    Column(modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)) {
                        if (playerState.currentItem != null && activeTab != BexTab.PLAYER) {
                            BexMiniPlayerBar(
                                playerState = playerState,
                                onTogglePlay = { viewModel.playerController.togglePlayPause() },
                                onNext = { viewModel.playerController.next() },
                                onExpand = { viewModel.playerController.setOverlayVisible(true) },
                            )
                        }
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            tonalElevation = 0.dp,
                            windowInsets = WindowInsets(0, 0, 0, 0),
                        ) {
                            primaryTabs.forEach { tab ->
                                val selected = activeTab == tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { viewModel.selectTab(tab) },
                                    icon = {
                                        Icon(
                                            imageVector = tabIcon(tab, selected),
                                            contentDescription = tab.label,
                                        )
                                    },
                                    label = { Text(tab.label) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.primary,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                    ),
                                    modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}"),
                                )
                            }
                            NavigationBarItem(
                                selected = activeTab == BexTab.DOWNLOADS || activeTab == BexTab.TOOLS,
                                onClick = { showMoreMenu = true },
                                icon = { Icon(Icons.Outlined.MoreHoriz, contentDescription = "More") },
                                label = { Text("More") },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                ),
                                modifier = Modifier.testTag("nav_tab_more"),
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (isWideScreen && !playerState.isInPipMode && !playerState.isFullscreenOverlayVisible) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxHeight(),
                    ) {
                        Spacer(modifier = Modifier.weight(1f))
                        primaryTabs.forEach { tab ->
                            val selected = activeTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(tab) },
                                icon = { Icon(tabIcon(tab, selected), contentDescription = tab.label) },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag("rail_tab_${tab.name.lowercase()}"),
                            )
                        }
                        NavigationRailItem(
                            selected = activeTab == BexTab.DOWNLOADS || activeTab == BexTab.TOOLS,
                            onClick = { showMoreMenu = true },
                            icon = { Icon(Icons.Outlined.MoreHoriz, contentDescription = "More") },
                            label = { Text("More") },
                            modifier = Modifier.testTag("rail_tab_more"),
                        )
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    when (activeTab) {
                        BexTab.HOME -> StudioHomeScreen(
                            storageStats = storageStats,
                            recentMedia = recentMedia,
                            favorites = favorites,
                            mountedRoots = mountedRoots,
                            onPickGallery = {
                                galleryPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo))
                            },
                            onOpenMediaFile = { openMediaLauncher.launch(arrayOf("video/*", "audio/*", "image/*")) },
                            onMountFolder = { mountFolderLauncher.launch(null) },
                            onOpenStreamDialog = { showStreamDialog = true },
                            onPlayMedia = { item, queue ->
                                viewModel.playerController.playItem(item, queue, settings.resumePlayback, openOverlay = true)
                            },
                            onRemoveRecent = { uri -> viewModel.removeRecentMedia(uri) },
                            onOpenFilesTab = { viewModel.selectTab(BexTab.FILES) },
                            onOpenMountedRoot = { root ->
                                viewModel.openMountedRoot(root, false)
                                viewModel.selectTab(BexTab.FILES)
                            },
                            onOpenToolsTab = { viewModel.selectTab(BexTab.TOOLS) },
                        )

                        BexTab.PLAYER -> PlayerScreen(
                            exoPlayer = connectedPlayer,
                            playerState = playerState,
                            eqState = eqState,
                            isFavorite = favorites.any { it.uri == playerState.currentItem?.uri },
                            gestureControlsEnabled = settings.gestureControls,
                            subtitleFontSizeSp = settings.subtitleFontSizeSp,
                            bookmarks = bookmarks,
                            playlists = playlists,
                            isOverlayMode = false,
                            onCollapse = { viewModel.selectTab(BexTab.HOME) },
                            onTogglePlay = { viewModel.playerController.togglePlayPause() },
                            onSeekTo = { viewModel.playerController.seekTo(it) },
                            onSeekBy = { viewModel.playerController.seekBy(it) },
                            onNext = { viewModel.playerController.next() },
                            onPrevious = { viewModel.playerController.previous() },
                            onSetSpeed = { viewModel.playerController.setSpeed(it) },
                            onCycleRepeat = { viewModel.playerController.cycleRepeatMode() },
                            onToggleShuffle = { viewModel.playerController.toggleShuffle() },
                            onCycleAspect = { viewModel.playerController.cycleAspectMode() },
                            onToggleLock = { viewModel.playerController.toggleControlsLock() },
                            onToggleAudioOnly = { viewModel.playerController.toggleAudioOnlyMode() },
                            onSetAbLoop = { viewModel.playerController.setAbLoopPoint() },
                            onSetSleepTimer = { viewModel.playerController.setSleepTimer(it) },
                            onPickSubtitle = { subtitlePicker.launch(arrayOf("*/*")) },
                            onToggleSubtitles = { viewModel.playerController.toggleSubtitles() },
                            onAdjustSubtitleOffset = { viewModel.playerController.adjustSubtitleOffset(it) },
                            onResetSubtitleOffset = { viewModel.playerController.resetSubtitleOffset() },
                            onEnterPip = enterPip,
                            onDownloadCurrent = { viewModel.downloadCurrentStream() },
                            onToggleFavorite = { playerState.currentItem?.let { viewModel.toggleFavoriteMedia(it) } },
                            onPlayQueueIndex = { viewModel.playerController.playQueueIndex(it) },
                            onRemoveQueueIndex = { viewModel.playerController.removeFromQueue(it) },
                            onAddBookmark = { viewModel.addBookmarkAtCurrentPosition(it) },
                            onDeleteBookmark = { viewModel.deleteBookmark(it) },
                            onAddToPlaylist = { viewModel.addCurrentToPlaylist(it) },
                            onCreatePlaylist = { viewModel.createPlaylist(it) },
                            onSetEqEnabled = { viewModel.playerController.setEqEnabled(it) },
                            onSetEqBand = { idx, level -> viewModel.playerController.setEqBand(idx, level) },
                            onApplyEqPreset = { viewModel.playerController.applyEqPreset(it) },
                            onSetBassBoost = { viewModel.playerController.setBassBoost(it) },
                            onSetVirtualizer = { viewModel.playerController.setVirtualizer(it) },
onLoadLyrics = { viewModel.playerController.loadLyrics() },
onImportM3u = { m3uImportPicker.launch(arrayOf("audio/x-mpegurl", "application/vnd.apple.mpegurl", "text/plain", "*/*")) },
onExportM3u = {
    pendingM3uExport = viewModel.exportM3uPlaylist()
    if (pendingM3uExport.isNotBlank()) m3uExportPicker.launch("Bex-Playlist.m3u")
},
onToggleTrackFade = { viewModel.playerController.setTrackFadeEnabled(!playerState.trackFadeEnabled) },
                            onPickGallery = {
                                galleryPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo))
                            },
                            onOpenMediaFile = { openMediaLauncher.launch(arrayOf("video/*", "audio/*", "image/*")) },
                            onOpenStreamDialog = { showStreamDialog = true },
                            onOpenDownloadsTab = { viewModel.selectTab(BexTab.DOWNLOADS) },
                            onDismissError = { viewModel.playerController.dismissError() },
                        )

                        BexTab.DOWNLOADS -> DownloadsScreen(
                            downloads = downloads,
                            searchResults = sourceSearchResults,
                            isSearching = isSearchingSources,
                            searchError = sourceSearchError,
                            prefilledUrl = prefilledDownloadUrl,
                            onConsumePrefilledUrl = { viewModel.consumePrefilledDownloadUrl() },
                            onStartDirectDownload = { url, title, kind -> viewModel.startDirectDownload(url, title, kind) },
                            onSearchSources = { q, kind -> viewModel.searchDownloadSources(q, kind) },
                            onOpenMusicSource = { source, query -> viewModel.openMusicSource(source, query) },
                            onLoadPodcastFeed = { url -> viewModel.loadPodcastFeed(url) },
                            onDownloadSourceItem = { viewModel.downloadSourceItem(it) },
                            onStreamSourceItem = { viewModel.streamSourceItem(it) },
                            onPlayCompletedDownload = { viewModel.playCompletedDownload(it) },
                            onRetryDownload = { viewModel.retryDownload(it) },
                            onCancelDownload = { viewModel.cancelDownload(it) },
                            onDeleteDownload = { entity, delFile -> viewModel.deleteDownload(entity, delFile) },
                            onClearFinished = { viewModel.clearFinishedDownloads() },
                            onOpenDownloadsFolder = { viewModel.openDownloadsFolder() },
                        )

                        BexTab.FILES -> FilesScreen(
                            primaryPane = primaryPane,
                            secondaryPane = secondaryPane,
                            dualPaneEnabled = dualPaneEnabled,
                            isWideScreen = isWideScreen,
                            gridView = settings.gridView,
                            clipboard = clipboard,
                            mountedRoots = mountedRoots,
                            favorites = favorites,
                            onToggleDualPane = { viewModel.toggleDualPane() },
                            onToggleGridView = { viewModel.setGridView(!settings.gridView) },
                            onOpenWorkspaceRoot = { viewModel.openWorkspaceRoot(it) },
                            onOpenTrashRoot = { viewModel.openTrashRoot(it) },
                            onOpenMountedRoot = { root, sec -> viewModel.openMountedRoot(root, sec) },
                            onMountFolder = { mountFolderLauncher.launch(null) },
                            onUnmountRoot = { viewModel.unmountRoot(it) },
                            onNavigateBreadcrumb = { seg, sec -> viewModel.navigateToBreadcrumb(seg, sec) },
                            onNavigateUp = { viewModel.navigateUp(it) },
                            onRefresh = { viewModel.refreshPane(it) },
                            onSearchChange = { q, sec -> viewModel.setSearchQuery(q, sec) },
                            onCategoryChange = { cat, sec -> viewModel.setCategoryFilter(cat, sec) },
                            onSortChange = { sort, sec -> viewModel.setSortOption(sort, sec) },
                            onTapNode = { node, sec -> viewModel.handleNodeTap(node, sec) },
                            onLongPressNode = { node, sec -> viewModel.toggleSelection(node.id, sec) },
                            onSelectAll = { viewModel.selectAll(it) },
                            onClearSelection = { viewModel.clearSelection(it) },
                            onCreateFolder = { name, sec -> viewModel.createFolder(name, sec) },
                            onCreateFile = { name, sec -> viewModel.createTextFile(name, "", sec) },
                            onImportFiles = { sec ->
                                importTargetSecondary = sec
                                importFilesLauncher.launch(arrayOf("*/*"))
                            },
                            onRenameNode = { node, name, sec -> viewModel.renameNode(node, name, sec) },
                            onDeleteNodes = { list, perm, sec -> viewModel.deleteNodes(list, perm, sec) },
                            onRestoreNode = { node, sec -> viewModel.restoreNode(node, sec) },
                            onEmptyTrash = { viewModel.emptyTrash() },
                            onCopyToClipboard = { list, move, sec -> viewModel.copyToClipboard(list, move, sec) },
                            onPasteClipboard = { viewModel.pasteClipboard(it) },
                            onClearClipboard = { viewModel.clearClipboard() },
                            onCompressNodes = { list, zipName, sec -> viewModel.compressNodes(list, zipName, sec) },
                            onExtractZip = { node, sec -> viewModel.extractZip(node, sec) },
                            onInspectNode = { viewModel.inspectNode(it) },
                            onEditTextNode = { viewModel.openTextEditor(it) },
                            onShareNodes = { viewModel.shareNodes(it) },
                            onToggleFavoriteFile = { viewModel.toggleFavoriteFile(it) },
                        )

                        BexTab.TOOLS -> ToolsScreen(
                            storageStats = storageStats,
                            duplicates = duplicates,
                            isScanningDuplicates = isScanningDuplicates,
                            streamBookmarks = streamBookmarks,
                            playlists = playlists,
                            playlistEntries = playlistEntries,
                            bookmarks = bookmarks,
                            settings = settings,
                            onRefreshStorage = { viewModel.refreshStorageStats() },
                            onScanDuplicates = { viewModel.scanDuplicates() },
                            onDeleteDuplicateKeepFirst = { viewModel.deleteDuplicateKeepFirst(it) },
                            onInspectFile = { viewModel.inspectNode(it) },
                            onOpenStreamDialog = { showStreamDialog = true },
                            onPlayStreamBookmark = { s ->
                                viewModel.playStreamUrl(s.url, s.title, saveBookmark = false)
                            },
                            onDeleteStreamBookmark = { viewModel.deleteStreamBookmark(it) },
                            onCreatePlaylist = { viewModel.createPlaylist(it) },
                            onDeletePlaylist = { viewModel.deletePlaylist(it) },
                            onPlayPlaylist = { entries ->
                                val items = entries.map { e ->
                                    BexMediaItem(
                                        uri = e.uri,
                                        title = e.title,
                                        subtitle = e.subtitle,
                                        kind = runCatching { MediaKind.valueOf(e.kind) }.getOrDefault(MediaKind.VIDEO),
                                        mimeType = e.mimeType,
                                        durationMs = e.durationMs,
                                        sizeBytes = e.sizeBytes,
                                        isRemoteStream = e.isRemoteStream,
                                    )
                                }
                                if (items.isNotEmpty()) {
                                    viewModel.playerController.playItem(items.first(), items, settings.resumePlayback, openOverlay = true)
                                }
                            },
                            onJumpBookmark = { bm ->
                                val item = BexMediaItem(bm.mediaUri, bm.mediaTitle, "Bookmarked moment", MediaKind.VIDEO)
                                viewModel.playerController.playItem(item, listOf(item), resumeIfAvailable = false, openOverlay = true)
                                viewModel.playerController.seekTo(bm.positionMs)
                            },
                            onDeleteBookmark = { viewModel.deleteBookmark(it) },
                            onOpenTrash = {
                                viewModel.openTrashRoot(false)
                                viewModel.selectTab(BexTab.FILES)
                            },
                            onSetDarkTheme = { viewModel.setDarkTheme(it) },
                            onSetShowHidden = { viewModel.setShowHiddenFiles(it) },
                            onSetResumePlayback = { viewModel.setResumePlayback(it) },
                            onSetGestures = { viewModel.setGestureControls(it) },
                            onSetSubtitleSize = { viewModel.setSubtitleFontSize(it) },
                        )
                    }

                    // Mini-player anchored on wide screens
                    if (isWideScreen && !playerState.isInPipMode && !playerState.isFullscreenOverlayVisible && playerState.currentItem != null && activeTab != BexTab.PLAYER) {
                        BexMiniPlayerBar(
                            playerState = playerState,
                            onTogglePlay = { viewModel.playerController.togglePlayPause() },
                            onNext = { viewModel.playerController.next() },
                            onExpand = { viewModel.playerController.setOverlayVisible(true) },
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 12.dp, start = 16.dp, end = 16.dp),
                        )
                    }
                }
            }
        }

        if (showMoreMenu) {
            AlertDialog(
                onDismissRequest = { showMoreMenu = false },
                title = { Text("More") },
                text = {
                    Column {
                        TextButton(onClick = { showMoreMenu = false; viewModel.selectTab(BexTab.DOWNLOADS) }) {
                            Text("Downloads")
                        }
                        TextButton(onClick = { showMoreMenu = false; viewModel.selectTab(BexTab.TOOLS) }) {
                            Text("Tools & Settings")
                        }
                        TextButton(onClick = {
                            showMoreMenu = false
                            viewModel.openTrashRoot(false)
                            viewModel.selectTab(BexTab.FILES)
                        }) { Text("Trash") }
                    }
                },
                confirmButton = { TextButton(onClick = { showMoreMenu = false }) { Text("Close") } },
            )
        }

        // Fullscreen Player Overlay (supports PiP cleanly)
        AnimatedVisibility(
            visible = playerState.isFullscreenOverlayVisible && playerState.currentItem != null,
            enter = slideInVertically(initialOffsetY = { it / 2 }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { it / 2 }) + fadeOut(),
        ) {
            PlayerScreen(
                exoPlayer = connectedPlayer,
                playerState = playerState,
                eqState = eqState,
                isFavorite = favorites.any { it.uri == playerState.currentItem?.uri },
                gestureControlsEnabled = settings.gestureControls,
                subtitleFontSizeSp = settings.subtitleFontSizeSp,
                bookmarks = bookmarks,
                playlists = playlists,
                isOverlayMode = true,
                onCollapse = { viewModel.playerController.setOverlayVisible(false) },
                onTogglePlay = { viewModel.playerController.togglePlayPause() },
                onSeekTo = { viewModel.playerController.seekTo(it) },
                onSeekBy = { viewModel.playerController.seekBy(it) },
                onNext = { viewModel.playerController.next() },
                onPrevious = { viewModel.playerController.previous() },
                onSetSpeed = { viewModel.playerController.setSpeed(it) },
                onCycleRepeat = { viewModel.playerController.cycleRepeatMode() },
                onToggleShuffle = { viewModel.playerController.toggleShuffle() },
                onCycleAspect = { viewModel.playerController.cycleAspectMode() },
                onToggleLock = { viewModel.playerController.toggleControlsLock() },
                onToggleAudioOnly = { viewModel.playerController.toggleAudioOnlyMode() },
                onSetAbLoop = { viewModel.playerController.setAbLoopPoint() },
                onSetSleepTimer = { viewModel.playerController.setSleepTimer(it) },
                onPickSubtitle = { subtitlePicker.launch(arrayOf("*/*")) },
                onToggleSubtitles = { viewModel.playerController.toggleSubtitles() },
                onAdjustSubtitleOffset = { viewModel.playerController.adjustSubtitleOffset(it) },
                onResetSubtitleOffset = { viewModel.playerController.resetSubtitleOffset() },
                onEnterPip = enterPip,
                onDownloadCurrent = { viewModel.downloadCurrentStream() },
                onToggleFavorite = { playerState.currentItem?.let { viewModel.toggleFavoriteMedia(it) } },
                onPlayQueueIndex = { viewModel.playerController.playQueueIndex(it) },
                onRemoveQueueIndex = { viewModel.playerController.removeFromQueue(it) },
                onAddBookmark = { viewModel.addBookmarkAtCurrentPosition(it) },
                onDeleteBookmark = { viewModel.deleteBookmark(it) },
                onAddToPlaylist = { viewModel.addCurrentToPlaylist(it) },
                onCreatePlaylist = { viewModel.createPlaylist(it) },
                onSetEqEnabled = { viewModel.playerController.setEqEnabled(it) },
                onSetEqBand = { idx, level -> viewModel.playerController.setEqBand(idx, level) },
                onApplyEqPreset = { viewModel.playerController.applyEqPreset(it) },
                onSetBassBoost = { viewModel.playerController.setBassBoost(it) },
                onSetVirtualizer = { viewModel.playerController.setVirtualizer(it) },
onLoadLyrics = { viewModel.playerController.loadLyrics() },
onImportM3u = { m3uImportPicker.launch(arrayOf("audio/x-mpegurl", "application/vnd.apple.mpegurl", "text/plain", "*/*")) },
onExportM3u = {
    pendingM3uExport = viewModel.exportM3uPlaylist()
    if (pendingM3uExport.isNotBlank()) m3uExportPicker.launch("Bex-Playlist.m3u")
},
onToggleTrackFade = { viewModel.playerController.setTrackFadeEnabled(!playerState.trackFadeEnabled) },
                onPickGallery = {
                    galleryPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo))
                },
                onOpenMediaFile = { openMediaLauncher.launch(arrayOf("video/*", "audio/*", "image/*")) },
                onOpenStreamDialog = { showStreamDialog = true },
                onOpenDownloadsTab = {
                    viewModel.playerController.setOverlayVisible(false)
                    viewModel.selectTab(BexTab.DOWNLOADS)
                },
                onDismissError = { viewModel.playerController.dismissError() },
                modifier = Modifier.background(MaterialTheme.colorScheme.background),
            )
        }
    }

    // Global Modals
    editorState?.let { state ->
        TextEditorDialog(
            state = state,
            onContentChange = { viewModel.updateEditorContent(it) },
            onSave = { viewModel.saveEditorContent() },
            onClose = { viewModel.closeTextEditor() },
        )
    }

    imageViewerNode?.let { node ->
        ImageViewerDialog(
            node = node,
            onInspect = {
                viewModel.closeImageViewer()
                viewModel.inspectNode(node)
            },
            onClose = { viewModel.closeImageViewer() },
        )
    }

    zipPreview?.let { (node, entries) ->
        ZipInspectorDialog(
            node = node,
            entries = entries,
            onExtract = { viewModel.extractZip(node, false) },
            onClose = { viewModel.closeZipInspector() },
        )
    }

    inspectorInfo?.let { info ->
        FileInspectorDialog(
            info = info,
            onCopyHash = { viewModel.emitMessage(it) },
            onClose = { viewModel.closeInspector() },
        )
    }

    if (showStreamDialog) {
        StreamUrlDialog(
            onPlay = { url, title ->
                showStreamDialog = false
                viewModel.playStreamUrl(url, title)
            },
            onDismiss = { showStreamDialog = false },
        )
    }

    // First-launch welcome: full-screen portrait artwork with a calm glass-inspired overlay.
    if (showWelcome) {
        val dismissWelcome = {
            welcomePreferences.edit().putBoolean("welcome_shown", true).apply()
            showWelcome = false
        }
        androidx.compose.ui.window.Dialog(
            onDismissRequest = dismissWelcome,
            properties = androidx.compose.ui.window.DialogProperties(
                usePlatformDefaultWidth = false,
                decorFitsSystemWindows = false,
            ),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(androidx.compose.ui.graphics.Color.Black)
                    .testTag("bex_welcome_screen"),
            ) {
                androidx.compose.foundation.Image(
                    painter = androidx.compose.ui.res.painterResource(id = com.example.R.drawable.welcome_shani),
                    contentDescription = "Welcome portrait",
                    contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .then(
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                Modifier.blur(2.dp)
                            } else Modifier
                        ),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            androidx.compose.ui.graphics.Brush.verticalGradient(
                                0f to androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.08f),
                                0.42f to androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.24f),
                                1f to androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.92f),
                            )
                        ),
                )
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .windowInsetsPadding(WindowInsets.safeDrawing)
                        .padding(horizontal = 28.dp, vertical = 30.dp),
                    verticalArrangement = androidx.compose.foundation.layout.Arrangement.SpaceBetween,
                ) {
                    Column(verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "BEX",
                            style = MaterialTheme.typography.labelLarge,
                            color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.82f),
                        )
                        Text(
                            text = "Your media.\nYour space.",
                            style = MaterialTheme.typography.displaySmall,
                            color = androidx.compose.ui.graphics.Color.White,
                        )
                        Text(
                            text = "A beautiful home for everything you love to play.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.84f),
                        )
                    }
                    Column(verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(18.dp)) {
                        Text(
                            text = "Bruce loves Shani ❤️",
                            style = MaterialTheme.typography.headlineSmall,
                            color = androidx.compose.ui.graphics.Color.White,
                        )
                        Text(
                            text = "Music, movies and files — beautifully organised, ready when you are.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.84f),
                        )
                        androidx.compose.material3.Button(
                            onClick = dismissWelcome,
                            modifier = Modifier.fillMaxWidth().height(56.dp).testTag("welcome_get_started"),
                            shape = androidx.compose.foundation.shape.RoundedCornerShape(18.dp),
                        ) {
                            Text("Let's get started")
                        }
                        Text(
                            text = "YOUR WORLD. YOUR SOUND. YOUR BEX.",
                            modifier = Modifier.align(Alignment.CenterHorizontally),
                            style = MaterialTheme.typography.labelSmall,
                            color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.72f),
                        )
                    }
                }
            }
        }
    }
}

private fun tabIcon(tab: BexTab, selected: Boolean) = when (tab) {
    BexTab.HOME -> if (selected) Icons.Rounded.Home else Icons.Outlined.Home
    BexTab.PLAYER -> if (selected) Icons.Rounded.PlayCircle else Icons.Outlined.PlayCircle
    BexTab.DOWNLOADS -> if (selected) Icons.Rounded.Download else Icons.Outlined.Download
    BexTab.FILES -> if (selected) Icons.Rounded.Folder else Icons.Outlined.Folder
    BexTab.TOOLS -> if (selected) Icons.Rounded.Build else Icons.Outlined.Build
}
