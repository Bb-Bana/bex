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
