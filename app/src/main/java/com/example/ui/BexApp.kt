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
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Home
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
                                onOpenPlayer = { viewModel.selectTab(BexTab.PLAYER) },
                            )
                        }
                        NavigationBar {
                            BexTab.entries.forEach { tab ->
                                val selected = activeTab == tab
                                val icon = when (tab) {
                                    BexTab.HOME -> if (selected) Icons.Rounded.Home else Icons.Outlined.Home
                                    BexTab.PLAYER -> if (selected) Icons.Rounded.PlayCircle else Icons.Outlined.PlayCircle
                                    BexTab.DOWNLOADS -> if (selected) Icons.Rounded.Download else Icons.Outlined.Download
                                    BexTab.FILES -> if (selected) Icons.Rounded.Folder else Icons.Outlined.Folder
                                    BexTab.TOOLS -> if (selected) Icons.Rounded.Build else Icons.Outlined.Build
                                }
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { viewModel.selectTab(tab) },
                                    icon = { Icon(icon, contentDescription = tab.label) },
                                    label = { Text(tab.label) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.primary,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                    ),
                                )
                            }
                        }
                    }
                }
            },
            content = { padding ->
                Row(
                    modifier = Modifier.fillMaxSize().padding(padding),
                    verticalAlignment = Alignment.Top,
                ) {
                    if (isWideScreen && !playerState.isInPipMode && !playerState.isFullscreenOverlayVisible) {
                        NavigationRail(
                            modifier = Modifier.fillMaxHeight(),
                            containerColor = MaterialTheme.colorScheme.surface,
                        ) {
                            Spacer(modifier = Modifier.padding(top = 16.dp))
                            BexTab.entries.forEach { tab ->
                                val selected = activeTab == tab
                                val icon = when (tab) {
                                    BexTab.HOME -> if (selected) Icons.Rounded.Home else Icons.Outlined.Home
                                    BexTab.PLAYER -> if (selected) Icons.Rounded.PlayCircle else Icons.Outlined.PlayCircle
                                    BexTab.DOWNLOADS -> if (selected) Icons.Rounded.Download else Icons.Outlined.Download
                                    BexTab.FILES -> if (selected) Icons.Rounded.Folder else Icons.Outlined.Folder
                                    BexTab.TOOLS -> if (selected) Icons.Rounded.Build else Icons.Outlined.Build
                                }
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { viewModel.selectTab(tab) },
                                    icon = { Icon(icon, contentDescription = tab.label) },
                                    label = { Text(tab.label) },
                                )
                            }
                        }
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                        when (activeTab) {
                            BexTab.HOME -> StudioHomeScreen(
                                recentMedia = recentMedia,
                                favorites = favorites,
                                playlists = playlists,
                                playlistEntries = playlistEntries,
                                bookmarks = bookmarks,
                                streamBookmarks = streamBookmarks,
                                playerState = playerState,
                                onPlay = { item, queue -> viewModel.playMedia(item, queue) },
                                onOpenFiles = { viewModel.selectTab(BexTab.FILES) },
                                onOpenPlayer = { viewModel.selectTab(BexTab.PLAYER) },
                                onOpenMedia = { openMediaLauncher.launch(arrayOf("video/*", "audio/*", "image/*")) },
                                onMountFolder = { mountFolderLauncher.launch(null) },
                                onOpenStream = { showStreamDialog = true },
                                onCreatePlaylist = viewModel::createPlaylist,
                                onDeletePlaylist = viewModel::deletePlaylist,
                                onAddToPlaylist = viewModel::addToPlaylist,
                                onRemovePlaylistItem = viewModel::removeFromPlaylist,
                                onToggleFavorite = viewModel::toggleFavorite,
                                onOpenInspector = viewModel::openInspector,
                                onClearRecents = viewModel::clearRecents,
                                onDeleteRecent = viewModel::deleteRecent,
                                onAddStreamBookmark = viewModel::addStreamBookmark,
                                onDeleteStreamBookmark = viewModel::deleteStreamBookmark,
                            )
