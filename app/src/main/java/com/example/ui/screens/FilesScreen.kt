package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.DriveFileMove
import androidx.compose.material.icons.automirrored.rounded.NoteAdd
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.DriveFileRenameOutline
import androidx.compose.material.icons.rounded.DriveFolderUpload
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RestoreFromTrash
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SelectAll
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Splitscreen
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.ViewList
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.db.FavoriteEntity
import com.example.data.db.MountedRootEntity
import com.example.data.model.BexFileNode
import com.example.data.model.BreadcrumbSegment
import com.example.data.model.ClipboardItem
import com.example.data.model.FileCategory
import com.example.data.model.SortOption
import com.example.data.model.StorageRootType
import com.example.data.repository.BexFileRepository
import com.example.ui.FilesPaneState
import com.example.ui.components.BexEmptyState
import com.example.ui.components.fileCategoryIcon
import com.example.ui.components.fileCategoryTint
import com.example.ui.components.fileSubtitle
import com.example.ui.formatBytes

@Composable
fun FilesScreen(
    primaryPane: FilesPaneState,
    secondaryPane: FilesPaneState,
    dualPaneEnabled: Boolean,
    isWideScreen: Boolean,
    gridView: Boolean,
    clipboard: ClipboardItem?,
    mountedRoots: List<MountedRootEntity>,
    favorites: List<FavoriteEntity>,
    onToggleDualPane: () -> Unit,
    onToggleGridView: () -> Unit,
    onOpenWorkspaceRoot: (Boolean) -> Unit,
    onOpenTrashRoot: (Boolean) -> Unit,
    onOpenMountedRoot: (MountedRootEntity, Boolean) -> Unit,
    onMountFolder: () -> Unit,
    onUnmountRoot: (String) -> Unit,
    onNavigateBreadcrumb: (BreadcrumbSegment, Boolean) -> Unit,
    onNavigateUp: (Boolean) -> Unit,
    onRefresh: (Boolean) -> Unit,
    onSearchChange: (String, Boolean) -> Unit,
    onCategoryChange: (FileCategory, Boolean) -> Unit,
    onSortChange: (SortOption, Boolean) -> Unit,
    onTapNode: (BexFileNode, Boolean) -> Unit,
    onLongPressNode: (BexFileNode, Boolean) -> Unit,
    onSelectAll: (Boolean) -> Unit,
    onClearSelection: (Boolean) -> Unit,
    onCreateFolder: (String, Boolean) -> Unit,
    onCreateFile: (String, Boolean) -> Unit,
    onImportFiles: (Boolean) -> Unit,
    onRenameNode: (BexFileNode, String, Boolean) -> Unit,
    onDeleteNodes: (List<BexFileNode>, Boolean, Boolean) -> Unit,
    onRestoreNode: (BexFileNode, Boolean) -> Unit,
    onEmptyTrash: () -> Unit,
    onCopyToClipboard: (List<BexFileNode>, Boolean, Boolean) -> Unit,
    onPasteClipboard: (Boolean) -> Unit,
    onClearClipboard: () -> Unit,
    onCompressNodes: (List<BexFileNode>, String, Boolean) -> Unit,
    onExtractZip: (BexFileNode, Boolean) -> Unit,
    onInspectNode: (BexFileNode) -> Unit,
    onEditTextNode: (BexFileNode) -> Unit,
    onShareNodes: (List<BexFileNode>) -> Unit,
    onToggleFavoriteFile: (BexFileNode) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        // Global Top Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 8.dp, top = 10.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Files", style = MaterialTheme.typography.headlineLarge)
                Text(
                    if (dualPaneEnabled) "Dual-pane commander active" else "Workspace, SAF & Archive manager",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(
                onClick = onToggleDualPane,
                modifier = Modifier.testTag("files_dual_pane_button"),
            ) {
                Icon(
                    Icons.Rounded.Splitscreen,
                    contentDescription = "Toggle dual pane",
                    tint = if (dualPaneEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(
                onClick = onToggleGridView,
                modifier = Modifier.testTag("files_grid_toggle_button"),
            ) {
                Icon(
                    if (gridView) Icons.Rounded.ViewList else Icons.Rounded.GridView,
                    contentDescription = "Toggle grid or list view",
                )
            }
            IconButton(
                onClick = onMountFolder,
                modifier = Modifier.testTag("files_mount_folder_button"),
            ) {
                Icon(Icons.Rounded.DriveFolderUpload, contentDescription = "Mount folder", tint = MaterialTheme.colorScheme.secondary)
            }
        }

        // Clipboard Paste Banner
        AnimatedVisibility(visible = clipboard != null) {
            clipboard?.let { clip ->
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                        .clip(RoundedCornerShape(14.dp)),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            if (clip.isMove) Icons.AutoMirrored.Rounded.DriveFileMove else Icons.Rounded.ContentCopy,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            "\${if (clip.isMove) "Move" else "Copy"} \${clip.nodes.size} item\${if (clip.nodes.size == 1) "" else "s"}",
                            style = MaterialTheme.typography.titleSmall,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(onClick = onClearClipboard) { Text("Cancel") }
                        Button(
                            onClick = { onPasteClipboard(false) },
                            modifier = Modifier.testTag("clipboard_paste_button"),
                        ) {
                            Icon(Icons.Rounded.ContentPaste, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Paste")
                        }
                    }
                }
            }
        }

        if (dualPaneEnabled) {
            if (isWideScreen) {
                Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    FilePaneView(
                        pane = primaryPane,
                        isSecondary = false,
                        gridView = gridView,
                        mountedRoots = mountedRoots,
                        favorites = favorites,
                        showPasteHere = clipboard != null,
                        onOpenWorkspaceRoot = { onOpenWorkspaceRoot(false) },
                        onOpenTrashRoot = { onOpenTrashRoot(false) },
                        onOpenMountedRoot = { onOpenMountedRoot(it, false) },
                        onUnmountRoot = onUnmountRoot,
                        onNavigateBreadcrumb = { onNavigateBreadcrumb(it, false) },
                        onNavigateUp = { onNavigateUp(false) },
                        onRefresh = { onRefresh(false) },
                        onSearchChange = { onSearchChange(it, false) },
                        onCategoryChange = { onCategoryChange(it, false) },
                        onSortChange = { onSortChange(it, false) },
                        onTapNode = { onTapNode(it, false) },
                        onLongPressNode = { onLongPressNode(it, false) },
                        onSelectAll = { onSelectAll(false) },
                        onClearSelection = { onClearSelection(false) },
                        onCreateFolder = { onCreateFolder(it, false) },
                        onCreateFile = { onCreateFile(it, false) },
                        onImportFiles = { onImportFiles(false) },
                        onRenameNode = { n, name -> onRenameNode(n, name, false) },
                        onDeleteNodes = { list, perm -> onDeleteNodes(list, perm, false) },
                        onRestoreNode = { onRestoreNode(it, false) },
                        onEmptyTrash = onEmptyTrash,
                        onCopyToClipboard = { list, move -> onCopyToClipboard(list, move, false) },
                        onPasteHere = { onPasteClipboard(false) },
                        onCompressNodes = { list, name -> onCompressNodes(list, name, false) },
                        onExtractZip = { onExtractZip(it, false) },
                        onInspectNode = onInspectNode,
                        onEditTextNode = onEditTextNode,
                        onShareNodes = onShareNodes,
                        onToggleFavoriteFile = onToggleFavoriteFile,
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                    )
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .fillMaxHeight()
                            .background(MaterialTheme.colorScheme.outline),
                    )
                    FilePaneView(
                        pane = secondaryPane,
                        isSecondary = true,
                        gridView = false,
                        mountedRoots = mountedRoots,
                        favorites = favorites,
                        showPasteHere = clipboard != null,
                        onOpenWorkspaceRoot = { onOpenWorkspaceRoot(true) },
                        onOpenTrashRoot = { onOpenTrashRoot(true) },
                        onOpenMountedRoot = { onOpenMountedRoot(it, true) },
                        onUnmountRoot = onUnmountRoot,
                        onNavigateBreadcrumb = { onNavigateBreadcrumb(it, true) },
                        onNavigateUp = { onNavigateUp(true) },
                        onRefresh = { onRefresh(true) },
                        onSearchChange = { onSearchChange(it, true) },
                        onCategoryChange = { onCategoryChange(it, true) },
                        onSortChange = { onSortChange(it, true) },
                        onTapNode = { onTapNode(it, true) },
                        onLongPressNode = { onLongPressNode(it, true) },
                        onSelectAll = { onSelectAll(true) },
                        onClearSelection = { onClearSelection(true) },
                        onCreateFolder = { onCreateFolder(it, true) },
                        onCreateFile = { onCreateFile(it, true) },
                        onImportFiles = { onImportFiles(true) },
                        onRenameNode = { n, name -> onRenameNode(n, name, true) },
                        onDeleteNodes = { list, perm -> onDeleteNodes(list, perm, true) },
                        onRestoreNode = { onRestoreNode(it, true) },
                        onEmptyTrash = onEmptyTrash,
                        onCopyToClipboard = { list, move -> onCopyToClipboard(list, move, true) },
                        onPasteHere = { onPasteClipboard(true) },
                        onCompressNodes = { list, name -> onCompressNodes(list, name, true) },
                        onExtractZip = { onExtractZip(it, true) },
                        onInspectNode = onInspectNode,
                        onEditTextNode = onEditTextNode,
                        onShareNodes = onShareNodes,
                        onToggleFavoriteFile = onToggleFavoriteFile,
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                    )
                }
            } else {
                // Stacked dual-pane on compact portrait phones
                Column(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    FilePaneView(
                        pane = primaryPane,
                        isSecondary = false,
                        gridView = false,
                        mountedRoots = mountedRoots,
                        favorites = favorites,
                        showPasteHere = clipboard != null,
                        onOpenWorkspaceRoot = { onOpenWorkspaceRoot(false) },
                        onOpenTrashRoot = { onOpenTrashRoot(false) },
                        onOpenMountedRoot = { onOpenMountedRoot(it, false) },
                        onUnmountRoot = onUnmountRoot,
                        onNavigateBreadcrumb = { onNavigateBreadcrumb(it, false) },
                        onNavigateUp = { onNavigateUp(false) },
                        onRefresh = { onRefresh(false) },
                        onSearchChange = { onSearchChange(it, false) },
                        onCategoryChange = { onCategoryChange(it, false) },
                        onSortChange = { onSortChange(it, false) },
                        onTapNode = { onTapNode(it, false) },
                        onLongPressNode = { onLongPressNode(it, false) },
                        onSelectAll = { onSelectAll(false) },
                        onClearSelection = { onClearSelection(false) },
                        onCreateFolder = { onCreateFolder(it, false) },
                        onCreateFile = { onCreateFile(it, false) },
                        onImportFiles = { onImportFiles(false) },
                        onRenameNode = { n, name -> onRenameNode(n, name, false) },
                        onDeleteNodes = { list, perm -> onDeleteNodes(list, perm, false) },
                        onRestoreNode = { onRestoreNode(it, false) },
                        onEmptyTrash = onEmptyTrash,
                        onCopyToClipboard = { list, move -> onCopyToClipboard(list, move, false) },
                        onPasteHere = { onPasteClipboard(false) },
                        onCompressNodes = { list, name -> onCompressNodes(list, name, false) },
                        onExtractZip = { onExtractZip(it, false) },
                        onInspectNode = onInspectNode,
                        onEditTextNode = onEditTextNode,
                        onShareNodes = onShareNodes,
                        onToggleFavoriteFile = onToggleFavoriteFile,
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                    )
                    HorizontalDivider(thickness = 2.dp, color = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
                    FilePaneView(
                        pane = secondaryPane,
                        isSecondary = true,
                        gridView = false,
                        mountedRoots = mountedRoots,
                        favorites = favorites,
                        showPasteHere = clipboard != null,
                        onOpenWorkspaceRoot = { onOpenWorkspaceRoot(true) },
                        onOpenTrashRoot = { onOpenTrashRoot(true) },
                        onOpenMountedRoot = { onOpenMountedRoot(it, true) },
                        onUnmountRoot = onUnmountRoot,
                        onNavigateBreadcrumb = { onNavigateBreadcrumb(it, true) },
                        onNavigateUp = { onNavigateUp(true) },
                        onRefresh = { onRefresh(true) },
                        onSearchChange = { onSearchChange(it, true) },
                        onCategoryChange = { onCategoryChange(it, true) },
                        onSortChange = { onSortChange(it, true) },
                        onTapNode = { onTapNode(it, true) },
                        onLongPressNode = { onLongPressNode(it, true) },
                        onSelectAll = { onSelectAll(true) },
                        onClearSelection = { onClearSelection(true) },
                        onCreateFolder = { onCreateFolder(it, true) },
                        onCreateFile = { onCreateFile(it, true) },
                        onImportFiles = { onImportFiles(true) },
                        onRenameNode = { n, name -> onRenameNode(n, name, true) },
                        onDeleteNodes = { list, perm -> onDeleteNodes(list, perm, true) },
                        onRestoreNode = { onRestoreNode(it, true) },
                        onEmptyTrash = onEmptyTrash,
                        onCopyToClipboard = { list, move -> onCopyToClipboard(list, move, true) },
                        onPasteHere = { onPasteClipboard(true) },
                        onCompressNodes = { list, name -> onCompressNodes(list, name, true) },
                        onExtractZip = { onExtractZip(it, true) },
                        onInspectNode = onInspectNode,
                        onEditTextNode = onEditTextNode,
                        onShareNodes = onShareNodes,
                        onToggleFavoriteFile = onToggleFavoriteFile,
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                    )
                }
            }
        } else {
            FilePaneView(
                pane = primaryPane,
                isSecondary = false,
                gridView = gridView,
                mountedRoots = mountedRoots,
                favorites = favorites,
                showPasteHere = false,
                onOpenWorkspaceRoot = { onOpenWorkspaceRoot(false) },
                onOpenTrashRoot = { onOpenTrashRoot(false) },
                onOpenMountedRoot = { onOpenMountedRoot(it, false) },
                onUnmountRoot = onUnmountRoot,
                onNavigateBreadcrumb = { onNavigateBreadcrumb(it, false) },
                onNavigateUp = { onNavigateUp(false) },
                onRefresh = { onRefresh(false) },
                onSearchChange = { onSearchChange(it, false) },
                onCategoryChange = { onCategoryChange(it, false) },
                onSortChange = { onSortChange(it, false) },
                onTapNode = { onTapNode(it, false) },
                onLongPressNode = { onLongPressNode(it, false) },
                onSelectAll = { onSelectAll(false) },
                onClearSelection = { onClearSelection(false) },
                onCreateFolder = { onCreateFolder(it, false) },
                onCreateFile = { onCreateFile(it, false) },
                onImportFiles = { onImportFiles(false) },
                onRenameNode = { n, name -> onRenameNode(n, name, false) },
                onDeleteNodes = { list, perm -> onDeleteNodes(list, perm, false) },
                onRestoreNode = { onRestoreNode(it, false) },
                onEmptyTrash = onEmptyTrash,
                onCopyToClipboard = { list, move -> onCopyToClipboard(list, move, false) },
                onPasteHere = { onPasteClipboard(false) },
                onCompressNodes = { list, name -> onCompressNodes(list, name, false) },
                onExtractZip = { onExtractZip(it, false) },
                onInspectNode = onInspectNode,
                onEditTextNode = onEditTextNode,
                onShareNodes = onShareNodes,
                onToggleFavoriteFile = onToggleFavoriteFile,
                onEditTextNode = onEditTextNode,
                onShareNodes = onShareNodes,
                onToggleFavoriteFile = onToggleFavoriteFile,
                modifier = Modifier.weight(1f).fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun FilePaneView(
    pane: FilesPaneState,
    isSecondary: Boolean,
    gridView: Boolean,
    mountedRoots: List<MountedRootEntity>,
    favorites: List<FavoriteEntity>,
    showPasteHere: Boolean,
    onOpenWorkspaceRoot: () -> Unit,
    onOpenTrashRoot: () -> Unit,
    onOpenMountedRoot: (MountedRootEntity) -> Unit,
    onUnmountRoot: (String) -> Unit,
    onNavigateBreadcrumb: (BreadcrumbSegment) -> Unit,
    onNavigateUp: () -> Unit,
    onRefresh: () -> Unit,
    onSearchChange: (String) -> Unit,
    onCategoryChange: (FileCategory) -> Unit,
    onSortChange: (SortOption) -> Unit,
    onTapNode: (BexFileNode) -> Unit,
    onLongPressNode: (BexFileNode) -> Unit,
    onSelectAll: () -> Unit,
    onClearSelection: () -> Unit,
    onCreateFolder: (String) -> Unit,
    onCreateFile: (String) -> Unit,
    onImportFiles: () -> Unit,
    onRenameNode: (BexFileNode, String) -> Unit,
    onDeleteNodes: (List<BexFileNode>, Boolean) -> Unit,
    onRestoreNode: (BexFileNode) -> Unit,
    onEmptyTrash: () -> Unit,
    onCopyToClipboard: (List<BexFileNode>, Boolean) -> Unit,
    onPasteHere: () -> Unit,
    onCompressNodes: (List<BexFileNode>, String) -> Unit,
    onExtractZip: (BexFileNode) -> Unit,
    onInspectNode: (BexFileNode) -> Unit,
    onEditTextNode: (BexFileNode) -> Unit,
    onShareNodes: (List<BexFileNode>) -> Unit,
    onToggleFavoriteFile: (BexFileNode) -> Unit,
    modifier: Modifier = Modifier,
) {
    var showSearch by remember { mutableStateOf(false) }
    var showSortMenu by remember { mutableStateOf(false) }
    var showNewFolderDialog by remember { mutableStateOf(false) }
    var showNewFileDialog by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<BexFileNode?>(null) }
    var compressTargets by remember { mutableStateOf<List<BexFileNode>?>(null) }

    val selectedNodes = remember(pane.items, pane.selectedIds) {
        pane.items.filter { it.id in pane.selectedIds }
    }

    Column(modifier = modifier) {
        // Root Switcher Chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            FilterChip(
                selected = pane.rootType == StorageRootType.WORKSPACE,
                onClick = onOpenWorkspaceRoot,
                label = { Text("Workspace") },
                leadingIcon = { Icon(Icons.Rounded.Folder, contentDescription = null, modifier = Modifier.size(16.dp)) },
            )
            mountedRoots.forEach { root ->
                FilterChip(
                    selected = pane.rootType == StorageRootType.SAF_TREE && pane.breadcrumbs.firstOrNull()?.pathOrUri == root.treeUri,
                    onClick = { onOpenMountedRoot(root) },
                    label = { Text(root.displayName, maxLines = 1) },
                    leadingIcon = { Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    trailingIcon = {
                        Icon(
                            Icons.Rounded.Close,
                            contentDescription = "Unmount \${root.displayName}",
                            modifier = Modifier
                                .size(16.dp)
                                .clickable { onUnmountRoot(root.treeUri) },
                        )
                    },
                )
            }
            FilterChip(
                selected = pane.rootType == StorageRootType.TRASH,
                onClick = onOpenTrashRoot,
                label = { Text("Trash") },
                leadingIcon = { Icon(Icons.Rounded.Delete, contentDescription = null, modifier = Modifier.size(16.dp)) },
            )
        }

        // Breadcrumb + Pane Action Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (pane.breadcrumbs.size > 1) {
                IconButton(onClick = onNavigateUp) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Parent folder", modifier = Modifier.size(20.dp))
                }
            }
            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                pane.breadcrumbs.forEachIndexed { idx, seg ->
                    Text(
                        text = seg.label,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (idx == pane.breadcrumbs.lastIndex) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable { onNavigateBreadcrumb(seg) }
                            .padding(horizontal = 6.dp, vertical = 10.dp),
                    )
                    if (idx < pane.breadcrumbs.lastIndex) {
                        Icon(
                            Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            if (showPasteHere && !pane.isSaf && pane.rootType != StorageRootType.TRASH) {
                IconButton(onClick = onPasteHere) {
                    Icon(Icons.Rounded.ContentPaste, contentDescription = "Paste into pane", tint = MaterialTheme.colorScheme.secondary)
                }
            }
            IconButton(onClick = { showSearch = !showSearch }) {
                Icon(Icons.Rounded.Search, contentDescription = "Search folder", modifier = Modifier.size(20.dp))
            }
            Box {
                IconButton(onClick = { showSortMenu = true }) {
                    Icon(Icons.AutoMirrored.Rounded.Sort, contentDescription = "Sort files", modifier = Modifier.size(20.dp))
                }
                DropdownMenu(expanded = showSortMenu, onDismissRequest = { showSortMenu = false }) {
                    SortOption.entries.forEach { opt ->
                        DropdownMenuItem(
                            text = { Text(opt.label) },
                            onClick = {
                                onSortChange(opt)
                                showSortMenu = false
                            },
                            trailingIcon = {
                                if (pane.sortOption == opt) Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                            },
                        )
                    }
                }
            }
            IconButton(onClick = onRefresh) {
                Icon(Icons.Rounded.Refresh, contentDescription = "Refresh", modifier = Modifier.size(20.dp))
            }
        }

        // Quick Search Input
        AnimatedVisibility(visible = showSearch) {
            OutlinedTextField(
                value = pane.searchQuery,
                onValueChange = onSearchChange,
                placeholder = { Text("Filter in this folder…") },
                singleLine = true,
                trailingIcon = {
                    if (pane.searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchChange("") }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp)
                    .testTag("files_search_input"),
            )
        }

        // Quick Create / Import Toolbar OR Multi-Select Action Bar
        if (selectedNodes.isNotEmpty()) {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp)
                    .clip(RoundedCornerShape(14.dp)),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onClearSelection) {
                        Icon(Icons.Rounded.Close, contentDescription = "Clear selection")
                    }
                    Text("\${selectedNodes.size} selected", style = MaterialTheme.typography.titleSmall)
                    IconButton(onClick = onSelectAll) {
                        Icon(Icons.Rounded.SelectAll, contentDescription = "Select all")
                    }
                    IconButton(onClick = { onCopyToClipboard(selectedNodes, false) }) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy")
                    }
                    IconButton(onClick = { onCopyToClipboard(selectedNodes, true) }) {
                        Icon(Icons.AutoMirrored.Rounded.DriveFileMove, contentDescription = "Move")
                    }
                    IconButton(onClick = { compressTargets = selectedNodes }) {
                        Icon(Icons.Rounded.Archive, contentDescription = "Compress to ZIP")
                    }
                    IconButton(onClick = { onShareNodes(selectedNodes) }) {
                        Icon(Icons.Rounded.Share, contentDescription = "Share")
                    }
                    IconButton(onClick = { onDeleteNodes(selectedNodes, pane.rootType == StorageRootType.TRASH) }) {
                        Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
                    }
                }
            }
        } else if (pane.rootType == StorageRootType.TRASH) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "Items wait safely before permanent removal",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                if (pane.items.isNotEmpty()) {
                    TextButton(onClick = onEmptyTrash, modifier = Modifier.testTag("empty_trash_button")) {
                        Icon(Icons.Rounded.DeleteSweep, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.error)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Empty", color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SmallActionPill(
                    icon = Icons.Rounded.CreateNewFolder,
                    label = "Folder",
                    onClick = { showNewFolderDialog = true },
                    modifier = Modifier.testTag(if (isSecondary) "new_folder_secondary" else "new_folder_button"),
                )
                SmallActionPill(
                    icon = Icons.AutoMirrored.Rounded.NoteAdd,
                    label = "File",
                    onClick = { showNewFileDialog = true },
                    modifier = Modifier.testTag(if (isSecondary) "new_file_secondary" else "new_file_button"),
                )
                if (!pane.isSaf) {
                    SmallActionPill(
                        icon = Icons.Rounded.UploadFile,
                        label = "Import",
                        onClick = onImportFiles,
                        modifier = Modifier.testTag(if (isSecondary) "import_secondary" else "import_files_button"),
                    )
                }
                FileCategory.entries.forEach { cat ->
                    FilterChip(
                        selected = pane.selectedCategory == cat,
                        onClick = { onCategoryChange(cat) },
                        label = { Text(cat.label) },
                    )
                }
            }
        }

        // File List / Grid Content
        val list = pane.filteredItems
        when {
            pane.isLoading -> {
                Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }
            }
            pane.error != null -> {
                BexEmptyState(
                    icon = Icons.Rounded.FolderOpen,
                    title = "Cannot read folder",
                    subtitle = pane.error,
                    action = { OutlinedButton(onClick = onRefresh) { Text("Retry") } },
                    modifier = Modifier.weight(1f),
                )
            }
            list.isEmpty() -> {
                BexEmptyState(
                    icon = if (pane.rootType == StorageRootType.TRASH) Icons.Rounded.Delete else Icons.Rounded.FolderOpen,
                    title = if (pane.rootType == StorageRootType.TRASH) "Recycle Bin is clean" else "This folder is empty",
                    subtitle = if (pane.rootType == StorageRootType.TRASH) {
                        "Deleted workspace items appear here until restored or cleared."
                    } else {
                        "Create a folder or file, or import media and documents from your device."
                    },
                    modifier = Modifier.weight(1f),
                )
            }
            gridView -> {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 128.dp),
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 6.dp, bottom = 110.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(list, key = { it.id }) { node ->
                        FileGridCard(
                            node = node,
                            selected = node.id in pane.selectedIds,
                            isStarred = favorites.any { it.uri == node.pathOrUri },
                            onTap = { onTapNode(node) },
                            onLongPress = { onLongPressNode(node) },
                            onRename = { renameTarget = node },
                            onDelete = { onDeleteNodes(listOf(node), pane.rootType == StorageRootType.TRASH) },
                            onRestore = { onRestoreNode(node) },
                            onCopy = { onCopyToClipboard(listOf(node), false) },
                            onMove = { onCopyToClipboard(listOf(node), true) },
                            onCompress = { compressTargets = listOf(node) },
                            onExtract = { onExtractZip(node) },
                            onInspect = { onInspectNode(node) },
                            onEdit = { onEditTextNode(node) },
                            onShare = { onShareNodes(listOf(node)) },
                            onToggleStar = { onToggleFavoriteFile(node) },
                        )
                    }
                }
            }
            else -> {
                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 110.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    items(list, key = { it.id }) { node ->
                        FileListRow(
                            node = node,
                            selected = node.id in pane.selectedIds,
                            isStarred = favorites.any { it.uri == node.pathOrUri },
                            onTap = { onTapNode(node) },
                            onLongPress = { onLongPressNode(node) },
                            onRename = { renameTarget = node },
                            onDelete = { onDeleteNodes(listOf(node), pane.rootType == StorageRootType.TRASH) },
                            onRestore = { onRestoreNode(node) },
                            onCopy = { onCopyToClipboard(listOf(node), false) },
                            onMove = { onCopyToClipboard(listOf(node), true) },
                            onCompress = { compressTargets = listOf(node) },
                            onExtract = { onExtractZip(node) },
                            onInspect = { onInspectNode(node) },
                            onEdit = { onEditTextNode(node) },
                            onShare = { onShareNodes(listOf(node)) },
                            onToggleStar = { onToggleFavoriteFile(node) },
                        )
                    }
                }
            }
        }
    }

    if (showNewFolderDialog) {
        TextInputDialog(
            title = "New Folder",
            label = "Folder name",
            confirmText = "Create",
            onConfirm = {
                onCreateFolder(it)
                showNewFolderDialog = false
            },
            onDismiss = { showNewFolderDialog = false },
        )
    }

    if (showNewFileDialog) {
        TextInputDialog(
            title = "New Text / Code File",
            label = "Filename (e.g. notes.md, config.json)",
            initialValue = "notes.md",
            confirmText = "Create",
            onConfirm = {
                onCreateFile(it)
                showNewFileDialog = false
            },
            onDismiss = { showNewFileDialog = false },
        )
    }

    renameTarget?.let { target ->
        TextInputDialog(
            title = "Rename",
            label = "New name",
            initialValue = target.name,
            confirmText = "Rename",
            onConfirm = { newName ->
                onRenameNode(target, newName)
                renameTarget = null
            },
            onDismiss = { renameTarget = null },
        )
    }

    compressTargets?.let { targets ->
        val defaultName = if (targets.size == 1) "\${targets.first().name.substringBeforeLast('.')}.zip" else "Bex_Archive.zip"
        TextInputDialog(
            title = "Compress to ZIP",
            label = "Archive name",
            initialValue = defaultName,
            confirmText = "Compress",
            onConfirm = { zipName ->
                onCompressNodes(targets, zipName)
                compressTargets = null
            },
            onDismiss = { compressTargets = null },
        )
    }
}

@Composable
private fun SmallActionPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
            Spacer(modifier = Modifier.width(5.dp))
            Text(label, style = MaterialTheme.typography.labelLarge)
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FileListRow(
    node: BexFileNode,
    selected: Boolean,
    isStarred: Boolean,
    onTap: () -> Unit,
    onLongPress: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
    onRestore: () -> Unit,
    onCopy: () -> Unit,
    onMove: () -> Unit,
    onCompress: () -> Unit,
    onExtract: () -> Unit,
    onInspect: () -> Unit,
    onEdit: () -> Unit,
    onShare: () -> Unit,
    onToggleStar: () -> Unit,
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val tint = fileCategoryTint(node, MaterialTheme.colorScheme.onSurfaceVariant)

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .border(
                width = if (selected) 1.5.dp else 1.dp,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                shape = RoundedCornerShape(14.dp),
            )
            .combinedClickable(onClick = onTap, onLongClick = onLongPress),
    ) {
        Row(
            modifier = Modifier.padding(start = 12.dp, end = 2.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(tint.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (selected) Icons.Rounded.CheckCircle else fileCategoryIcon(node),
                    contentDescription = node.category.label,
                    tint = if (selected) MaterialTheme.colorScheme.primary else tint,
                    modifier = Modifier.size(22.dp),
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = node.name,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (isStarred) {
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(Icons.Rounded.Star, contentDescription = "Starred", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(14.dp))
                    }
                }
                Text(
                    text = fileSubtitle(node),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Box {
                IconButton(onClick = { menuExpanded = true }) {
                    Icon(Icons.Rounded.MoreVert, contentDescription = "File actions")
                }
                FileContextMenu(
                    expanded = menuExpanded,
                    node = node,
                    isStarred = isStarred,
                    onDismiss = { menuExpanded = false },
                    onOpen = onTap,
                    onEdit = onEdit,
                    onRename = onRename,
                    onCopy = onCopy,
                    onMove = onMove,
                    onCompress = onCompress,
                    onExtract = onExtract,
                    onInspect = onInspect,
                    onShare = onShare,
                    onToggleStar = onToggleStar,
                    onRestore = onRestore,
                    onDelete = onDelete,
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FileGridCard(
    node: BexFileNode,
    selected: Boolean,
    isStarred: Boolean,
    onTap: () -> Unit,
    onLongPress: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
    onRestore: () -> Unit,
    onCopy: () -> Unit,
    onMove: () -> Unit,
    onCompress: () -> Unit,
    onExtract: () -> Unit,
    onInspect: () -> Unit,
    onEdit: () -> Unit,
    onShare: () -> Unit,
    onToggleStar: () -> Unit,
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val tint = fileCategoryTint(node, MaterialTheme.colorScheme.onSurfaceVariant)

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .border(
                width = if (selected) 1.5.dp else 1.dp,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                shape = RoundedCornerShape(16.dp),
            )
            .combinedClickable(onClick = onTap, onLongClick = onLongPress),
    ) {
        Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .align(Alignment.Center)
                        .clip(RoundedCornerShape(16.dp))
                        .background(tint.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (selected) Icons.Rounded.CheckCircle else fileCategoryIcon(node),
                        contentDescription = null,
                        tint = if (selected) MaterialTheme.colorScheme.primary else tint,
                        modifier = Modifier.size(28.dp),
                    )
                }
                Box(modifier = Modifier.align(Alignment.TopEnd)) {
                    IconButton(onClick = { menuExpanded = true }) {
                        Icon(Icons.Rounded.MoreVert, contentDescription = "More actions", modifier = Modifier.size(18.dp))
                    }
                    FileContextMenu(
                        expanded = menuExpanded,
                        node = node,
                        isStarred = isStarred,
                        onDismiss = { menuExpanded = false },
                        onOpen = onTap,
                        onEdit = onEdit,
                        onRename = onRename,
                        onCopy = onCopy,
                        onMove = onMove,
                        onCompress = onCompress,
                        onExtract = onExtract,
                        onInspect = onInspect,
                        onShare = onShare,
                        onToggleStar = onToggleStar,
                        onRestore = onRestore,
                        onDelete = onDelete,
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                node.name,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                if (node.isDirectory) "Folder" else formatBytes(node.sizeBytes),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun FileContextMenu(
    expanded: Boolean,
    node: BexFileNode,
    isStarred: Boolean,
    onDismiss: () -> Unit,
    onOpen: () -> Unit,
    onEdit: () -> Unit,
    onRename: () -> Unit,
    onCopy: () -> Unit,
    onMove: () -> Unit,
    onCompress: () -> Unit,
    onExtract: () -> Unit,
    onInspect: () -> Unit,
    onShare: () -> Unit,
    onToggleStar: () -> Unit,
    onRestore: () -> Unit,
    onDelete: () -> Unit,
) {
    DropdownMenu(expanded = expanded, onDismissRequest = onDismiss) {
        if (node.isTrashed) {
            DropdownMenuItem(
                text = { Text("Restore to Downloads") },
                leadingIcon = { Icon(Icons.Rounded.RestoreFromTrash, contentDescription = null) },
                onClick = { onDismiss(); onRestore() },
            )
            DropdownMenuItem(
                text = { Text("Delete Permanently", color = MaterialTheme.colorScheme.error) },
                leadingIcon = { Icon(Icons.Rounded.DeleteForever, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
                onClick = { onDismiss(); onDelete() },
            )
            return@DropdownMenu
        }
        DropdownMenuItem(
            text = { Text(if (node.isDirectory) "Open Folder" else "Open / Play") },
            leadingIcon = { Icon(if (node.isDirectory) Icons.Rounded.FolderOpen else Icons.Rounded.PlayArrow, contentDescription = null) },
            onClick = { onDismiss(); onOpen() },
        )
        if (BexFileRepository.isTextEditable(node)) {
            DropdownMenuItem(
                text = { Text("Edit Text / Code") },
                leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null) },
                onClick = { onDismiss(); onEdit() },
            )
        }
        if (node.extension == "zip") {
            DropdownMenuItem(
                text = { Text("Extract ZIP Here") },
                leadingIcon = { Icon(Icons.Rounded.Archive, contentDescription = null) },
                onClick = { onDismiss(); onExtract() },
            )
        }
        DropdownMenuItem(
            text = { Text(if (isStarred) "Unstar" else "Star Item") },
            leadingIcon = { Icon(if (isStarred) Icons.Rounded.Star else Icons.Rounded.StarOutline, contentDescription = null) },
            onClick = { onDismiss(); onToggleStar() },
        )
        DropdownMenuItem(
            text = { Text("Rename") },
            leadingIcon = { Icon(Icons.Rounded.DriveFileRenameOutline, contentDescription = null) },
            onClick = { onDismiss(); onRename() },
        )
        DropdownMenuItem(
            text = { Text("Copy") },
            leadingIcon = { Icon(Icons.Rounded.ContentCopy, contentDescription = null) },
            onClick = { onDismiss(); onCopy() },
        )
        DropdownMenuItem(
            text = { Text("Move") },
            leadingIcon = { Icon(Icons.AutoMirrored.Rounded.DriveFileMove, contentDescription = null) },
            onClick = { onDismiss(); onMove() },
        )
        DropdownMenuItem(
            text = { Text("Compress to ZIP") },
            leadingIcon = { Icon(Icons.Rounded.Archive, contentDescription = null) },
            onClick = { onDismiss(); onCompress() },
        )
        if (!node.isDirectory) {
            DropdownMenuItem(
                text = { Text("Share") },
                leadingIcon = { Icon(Icons.Rounded.Share, contentDescription = null) },
                onClick = { onDismiss(); onShare() },
            )
        }
        DropdownMenuItem(
            text = { Text("Inspector & Checksums") },
            leadingIcon = { Icon(Icons.Rounded.Info, contentDescription = null) },
            onClick = { onDismiss(); onInspect() },
        )
        DropdownMenuItem(
            text = { Text(if (node.isSaf) "Delete" else "Move to Trash", color = MaterialTheme.colorScheme.error) },
            leadingIcon = { Icon(Icons.Rounded.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
            onClick = { onDismiss(); onDelete() },
        )
    }
}
