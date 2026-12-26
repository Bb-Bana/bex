package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Podcasts
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RssFeed
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.VideoFile
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.db.DownloadEntity
import com.example.data.model.DownloadSourceItem
import com.example.data.model.DownloadSourceKind
import com.example.data.model.MediaKind
import com.example.data.repository.BexDownloadRepository
import com.example.ui.components.SectionHeader
import com.example.ui.formatBytes

@Composable
fun DownloadsScreen(
    downloads: List<DownloadEntity>,
    searchResults: List<DownloadSourceItem>,
    isSearching: Boolean,
    searchError: String?,
    prefilledUrl: String?,
    onConsumePrefilledUrl: () -> Unit,
    onStartDirectDownload: (url: String, title: String, kind: MediaKind?) -> Unit,
    onSearchSources: (query: String, kind: DownloadSourceKind) -> Unit,
    onLoadPodcastFeed: (feedUrl: String) -> Unit,
    onDownloadSourceItem: (DownloadSourceItem) -> Unit,
    onStreamSourceItem: (DownloadSourceItem) -> Unit,
    onPlayCompletedDownload: (DownloadEntity) -> Unit,
    onRetryDownload: (DownloadEntity) -> Unit,
    onCancelDownload: (String) -> Unit,
    onDeleteDownload: (DownloadEntity, Boolean) -> Unit,
    onClearFinished: () -> Unit,
    onOpenDownloadsFolder: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var mode by remember { mutableStateOf("search") } // search, url, rss
    var searchQuery by remember { mutableStateOf("") }
    var selectedKind by remember { mutableStateOf(DownloadSourceKind.ALL) }
    var directUrl by remember(prefilledUrl) { mutableStateOf(prefilledUrl.orEmpty()) }
    var directTitle by remember { mutableStateOf("") }
    var rssUrl by remember { mutableStateOf("") }
    var showQueueOnly by remember { mutableStateOf(false) }

    LaunchedEffect(prefilledUrl) {
        if (!prefilledUrl.isNullOrBlank()) {
            mode = "url"
            directUrl = prefilledUrl
            onConsumePrefilledUrl()
        }
    }

    val activeCount = remember(downloads) { downloads.count { it.status == "DOWNLOADING" || it.status == "QUEUED" } }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Get Music & Movies", style = MaterialTheme.typography.headlineLarge)
                    Text(
                        "Direct links, Podcast RSS & open public-domain catalogs",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(onClick = onOpenDownloadsFolder, modifier = Modifier.testTag("downloads_open_folder")) {
                    Icon(Icons.Rounded.FolderOpen, contentDescription = "Open saved files", tint = MaterialTheme.colorScheme.secondary)
                }
            }
        }

        // Source Mode Switcher
        item {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterChip(
                    selected = !showQueueOnly && mode == "search",
                    onClick = { showQueueOnly = false; mode = "search" },
                    label = { Text("Discover Open") },
                    leadingIcon = { Icon(Icons.Rounded.Public, contentDescription = null, modifier = Modifier.size(16.dp)) },
                )
                FilterChip(
                    selected = !showQueueOnly && mode == "url",
                    onClick = { showQueueOnly = false; mode = "url" },
                    label = { Text("Direct URL") },
                    leadingIcon = { Icon(Icons.Rounded.Link, contentDescription = null, modifier = Modifier.size(16.dp)) },
                )
                FilterChip(
                    selected = !showQueueOnly && mode == "rss",
                    onClick = { showQueueOnly = false; mode = "rss" },
                    label = { Text("Podcast RSS") },
                    leadingIcon = { Icon(Icons.Rounded.RssFeed, contentDescription = null, modifier = Modifier.size(16.dp)) },
                )
                FilterChip(
                    selected = showQueueOnly,
                    onClick = { showQueueOnly = true },
                    label = { Text(if (activeCount > 0) "Queue ($activeCount active)" else "Queue (${downloads.size})") },
                    leadingIcon = { Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp)) },
                )
            }
        }

        if (!showQueueOnly) {
            // Mode Input Panel
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(22.dp)),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        when (mode) {
                            "search" -> {
                                Text(
                                    "Search public-domain & Creative Commons music, live concerts, classic movies, and audiobooks via Internet Archive.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                OutlinedTextField(
                                    value = searchQuery,
                                    onValueChange = { searchQuery = it },
                                    placeholder = { Text("e.g. jazz, classical, sci-fi, chaplin…") },
                                    singleLine = true,
                                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                                    modifier = Modifier.fillMaxWidth().testTag("downloads_search_input"),
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    DownloadSourceKind.entries.filter { it != DownloadSourceKind.PODCAST }.forEach { kind ->
                                        FilterChip(
                                            selected = selectedKind == kind,
                                            onClick = { selectedKind = kind },
                                            label = { Text(kind.label) },
                                            leadingIcon = {
                                                Icon(
                                                    when (kind) {
                                                        DownloadSourceKind.MUSIC -> Icons.Rounded.MusicNote
                                                        DownloadSourceKind.MOVIES -> Icons.Rounded.Movie
                                                        else -> Icons.Rounded.Public
                                                    },
