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
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onInspectFile(file) },
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(file.name, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(formatBytes(file.sizeBytes), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }
        }

        // Duplicate File Finder (SHA-256)
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(20.dp)),
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.FileCopy, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Duplicate Finder", style = MaterialTheme.typography.titleLarge)
                            Text(
                                "Exact byte-for-byte SHA-256 content matching",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    Button(
                        onClick = onScanDuplicates,
                        enabled = !isScanningDuplicates,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("scan_duplicates_button"),
                    ) {
                        if (isScanningDuplicates) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Scanning SHA-256…")
                        } else {
                            Icon(Icons.Rounded.CleaningServices, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Scan Workspace for Duplicates")
                        }
                    }
                    duplicates.forEach { group ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        "\${group.files.size} copies • \${formatBytes(group.wastedBytes)} recoverable",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                    OutlinedButton(onClick = { onDeleteDuplicateKeepFirst(group) }) {
                                        Text("Keep 1")
                                    }
                                }
                                group.files.forEach { f ->
                                    Text("• \${f.name} (\${formatBytes(f.sizeBytes)})", style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Custom Stream Bookmarks
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionHeader(
                    title = "Saved Streams (\${streamBookmarks.size})",
                    actionLabel = "Add URL",
                    onAction = onOpenStreamDialog,
                )
                if (streamBookmarks.isEmpty()) {
                    Text(
                        "Save your favorite HLS (.m3u8), DASH (.mpd), radio, or direct MP4/MP3 stream URLs for one-tap playback.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    streamBookmarks.forEach { stream ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onPlayStreamBookmark(stream) },
                        ) {
                            Row(
                                modifier = Modifier.padding(start = 14.dp, end = 2.dp, top = 8.dp, bottom = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(Icons.Rounded.Link, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(stream.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(stream.url, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                IconButton(onClick = { onDeleteStreamBookmark(stream.url) }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove stream", modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        }

        // Playlists
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionHeader(
                    title = "Playlists (\${playlists.size})",
                    actionLabel = "New +",
                    onAction = { showCreatePlaylistDialog = true },
                )
                if (playlists.isEmpty()) {
                    OutlinedButton(onClick = { showCreatePlaylistDialog = true }, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Create First Playlist")
                    }
                } else {
                    playlists.forEach { pl ->
                        val entries = playlistEntries.filter { it.playlistId == pl.id }
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable(enabled = entries.isNotEmpty()) { onPlayPlaylist(entries) },
                        ) {
                            Row(
                                modifier = Modifier.padding(start = 14.dp, end = 2.dp, top = 8.dp, bottom = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(Icons.Rounded.PlaylistPlay, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(pl.name, style = MaterialTheme.typography.titleSmall)
                                    Text("\${entries.size} track\${if (entries.size == 1) "" else "s"}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                if (entries.isNotEmpty()) {
                                    IconButton(onClick = { onPlayPlaylist(entries) }) {
                                        Icon(Icons.Rounded.PlayArrow, contentDescription = "Play playlist", tint = MaterialTheme.colorScheme.primary)
                                    }
                                }
                                IconButton(onClick = { onDeletePlaylist(pl.id) }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete playlist", modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        }

        // Timestamped Bookmarks
        if (bookmarks.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionHeader(title = "Saved Moments (\${bookmarks.size})")
                    bookmarks.take(8).forEach { bm ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onJumpBookmark(bm) },
                        ) {
                            Row(
                                modifier = Modifier.padding(start = 14.dp, end = 2.dp, top = 8.dp, bottom = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(Icons.Rounded.Bookmark, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(bm.note, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("\${bm.mediaTitle} • \${formatDuration(bm.positionMs)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                                }
                                IconButton(onClick = { onDeleteBookmark(bm.id) }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete bookmark", modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        }

        // Settings
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(22.dp)),
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Settings", style = MaterialTheme.typography.headlineMedium)
                    SettingSwitchRow(
                        icon = Icons.Rounded.DarkMode,
                        title = "Dark Studio Theme",
                        subtitle = "Obsidian low-glare cinema palette",
                        checked = settings.darkTheme,
                        onCheckedChange = onSetDarkTheme,
                        modifier = Modifier.testTag("settings_dark_theme_switch"),
                    )
                    SettingSwitchRow(
                        icon = Icons.Rounded.Visibility,
                        title = "Show Hidden Files",
                        subtitle = "Display .dotfiles in folder listings",
                        checked = settings.showHiddenFiles,
                        onCheckedChange = onSetShowHidden,
                    )
                    SettingSwitchRow(
                        icon = Icons.Rounded.PlayArrow,
                        title = "Auto-Resume Playback",
                        subtitle = "Remember timestamp for videos and audio",
                        checked = settings.resumePlayback,
                        onCheckedChange = onSetResumePlayback,
                    )
                    SettingSwitchRow(
                        icon = Icons.Rounded.TouchApp,
                        title = "Video Gesture Controls",
                        subtitle = "Edge swipe brightness/volume & double-tap seek",
                        checked = settings.gestureControls,
                        onCheckedChange = onSetGestures,
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text("Subtitle Text Size", style = MaterialTheme.typography.titleSmall)
                            Text("\${settings.subtitleFontSizeSp.toInt()} sp", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        }
                        Slider(
                            value = settings.subtitleFontSizeSp,
                            onValueChange = onSetSubtitleSize,
                            valueRange = 12f..28f,
                        )
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Text(
                        "Bex 1.0 • Privacy-first local media player & file studio using zero-permission Android Photo Picker and Storage Access Framework.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }

    if (showCreatePlaylistDialog) {
        TextInputDialog(
            title = "New Playlist",
            label = "Playlist name",
            confirmText = "Create",
            onConfirm = {
                onCreatePlaylist(it)
                showCreatePlaylistDialog = false
            },
            onDismiss = { showCreatePlaylistDialog = false },
        )
    }
}

@Composable
private fun SettingSwitchRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(22.dp))
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
