package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FileCopy
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RestoreFromTrash
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.db.BookmarkEntity
import com.example.data.db.PlaylistEntity
import com.example.data.db.PlaylistEntryEntity
import com.example.data.db.StreamBookmarkEntity
import com.example.data.model.BexFileNode
import com.example.data.model.BexMediaItem
import com.example.data.model.BexSettings
import com.example.data.model.DuplicateGroup
import com.example.data.model.FileCategory
import com.example.data.model.MediaKind
import com.example.data.model.StorageStats
import com.example.ui.components.SectionHeader
import com.example.ui.components.StorageDonutChart
import com.example.ui.formatBytes
import com.example.ui.formatDuration

@Composable
fun ToolsScreen(
    storageStats: StorageStats,
    duplicates: List<DuplicateGroup>,
    isScanningDuplicates: Boolean,
    streamBookmarks: List<StreamBookmarkEntity>,
    playlists: List<PlaylistEntity>,
    playlistEntries: List<PlaylistEntryEntity>,
    bookmarks: List<BookmarkEntity>,
    settings: BexSettings,
    onRefreshStorage: () -> Unit,
    onScanDuplicates: () -> Unit,
    onDeleteDuplicateKeepFirst: (DuplicateGroup) -> Unit,
    onInspectFile: (BexFileNode) -> Unit,
    onOpenStreamDialog: () -> Unit,
    onPlayStreamBookmark: (StreamBookmarkEntity) -> Unit,
    onDeleteStreamBookmark: (String) -> Unit,
    onCreatePlaylist: (String) -> Unit,
    onDeletePlaylist: (Long) -> Unit,
    onPlayPlaylist: (List<PlaylistEntryEntity>) -> Unit,
    onJumpBookmark: (BookmarkEntity) -> Unit,
    onDeleteBookmark: (Long) -> Unit,
    onOpenTrash: () -> Unit,
    onSetDarkTheme: (Boolean) -> Unit,
    onSetShowHidden: (Boolean) -> Unit,
    onSetResumePlayback: (Boolean) -> Unit,
    onSetGestures: (Boolean) -> Unit,
    onSetSubtitleSize: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    var showCreatePlaylistDialog by remember { mutableStateOf(false) }
    val usedRatio = if (storageStats.deviceTotalBytes > 0L) {
        storageStats.deviceUsedBytes.toFloat() / storageStats.deviceTotalBytes.toFloat()
    } else 0f

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text("Tools & Studio", style = MaterialTheme.typography.headlineLarge)
                    Text(
                        "Storage analyzer, SHA-256 deduplication & preferences",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(onClick = onRefreshStorage, modifier = Modifier.testTag("tools_refresh_storage")) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Rescan storage")
                }
            }
        }

        // Storage Analyzer Card
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(22.dp)),
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        StorageDonutChart(
                            usedRatio = usedRatio,
                            centerLabel = "${(usedRatio * 100).toInt()}%",
                            centerSubLabel = "DEVICE",
                            modifier = Modifier.size(104.dp),
                            strokeWidth = 10.dp,
                        )
                        Spacer(modifier = Modifier.width(18.dp))
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Storage, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Storage Analyzer", style = MaterialTheme.typography.titleLarge)
                            }
                            Text(
                                "Used: ${formatBytes(storageStats.deviceUsedBytes)}\nFree: ${formatBytes(storageStats.deviceFreeBytes)}\nTotal: ${formatBytes(storageStats.deviceTotalBytes)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                "Workspace: ${formatBytes(storageStats.workspaceTotalBytes)} • ${storageStats.totalFileCount} files, ${storageStats.totalFolderCount} folders",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.tertiary,
                            )
                        }
                    }

                    // Category breakdown bars
                    if (storageStats.workspaceTotalBytes > 0L) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        FileCategory.entries.filter { it != FileCategory.ALL }.forEach { cat ->
                            val bytes = storageStats.categoryBytes[cat] ?: 0L
                            val count = storageStats.categoryCounts[cat] ?: 0
                            if (bytes > 0L || count > 0) {
                                val ratio = (bytes.toFloat() / storageStats.workspaceTotalBytes.toFloat()).coerceIn(0f, 1f)
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Text("${cat.label} ($count)", style = MaterialTheme.typography.labelSmall)
                                        Text(formatBytes(bytes), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    LinearProgressIndicator(
                                        progress = { ratio },
                                        modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
                                        color = MaterialTheme.colorScheme.secondary,
                                        trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    )
                                }
                            }
                        }
                    }

                    // Trash Quick Jump
                    OutlinedButton(onClick = onOpenTrash, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Rounded.RestoreFromTrash, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Open Recycle Bin (${formatBytes(storageStats.trashBytes)})")
                    }
                }
            }
        }

        // Largest Files
        if (storageStats.largestFiles.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionHeader(title = "Largest Workspace Files")
                    storageStats.largestFiles.take(5).forEach { file ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
