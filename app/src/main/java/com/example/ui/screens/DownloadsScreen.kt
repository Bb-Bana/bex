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
    onOpenMusicSource: (source: String, query: String) -> Unit,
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
    var showMoreSources by remember { mutableStateOf(false) }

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
                    Text("Get", style = MaterialTheme.typography.headlineLarge)
                    Text(
                        "Find music and movies you can actually save for offline playback",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(onClick = onOpenDownloadsFolder, modifier = Modifier.testTag("downloads_open_folder")) {
                    Icon(Icons.Rounded.FolderOpen, contentDescription = "Open saved files", tint = MaterialTheme.colorScheme.secondary)
                }
            }
        }

        // External music services open their official apps or websites.
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Search across music services", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("YouTube Music", "YouTube", "CeeNaija", "Audius", "Bandcamp", "SoundCloud").forEach { source ->
                        FilterChip(selected = false, onClick = { onOpenMusicSource(source, searchQuery) }, label = { Text(source) })
                    }
                }
                Text("Audius tracks can play inside Bex. YouTube Music opens its official app when installed (or its web player); YouTube, CeeNaija, Bandcamp and SoundCloud open their own search pages. Protected streams stay with their providers.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
                    selected = !showQueueOnly && showMoreSources,
                    onClick = { showQueueOnly = false; showMoreSources = !showMoreSources },
                    label = { Text(if (showMoreSources) "Fewer options" else "More ways") },
                )
                if (showMoreSources) {
                    FilterChip(
                        selected = !showQueueOnly && mode == "url",
                        onClick = { showQueueOnly = false; mode = "url" },
                        label = { Text("Direct link") },
                        leadingIcon = { Icon(Icons.Rounded.Link, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    )
                    FilterChip(
                        selected = !showQueueOnly && mode == "rss",
                        onClick = { showQueueOnly = false; mode = "rss" },
                        label = { Text("Podcast feed") },
                        leadingIcon = { Icon(Icons.Rounded.RssFeed, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    )
                }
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
                                    "Search Internet Archive and Wikimedia Commons for downloadable music and movies. Check each item's licence before saving or sharing.",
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
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp),
                                                )
                                            },
                                        )
                                    }
                                }
                                Button(
                                    onClick = { onSearchSources(searchQuery, selectedKind) },
                                    enabled = searchQuery.isNotBlank() && !isSearching,
                                    modifier = Modifier.fillMaxWidth().testTag("downloads_search_button"),
                                ) {
                                    if (isSearching) {
                                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("Searching sources…")
                                    } else {
                                        Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Find downloadable files")
                                    }
                                }
                            }
                            "url" -> {
                                Text(
                                    "Paste any direct HTTP/HTTPS link to an MP3, FLAC, M4A, WAV, OGG, MP4, MKV, or WebM file. Bex auto-sorts saved items into Music or Videos.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                OutlinedTextField(
                                    value = directUrl,
                                    onValueChange = { directUrl = it },
                                    label = { Text("Direct media URL (https://…)") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth().testTag("direct_download_url_input"),
                                )
                                OutlinedTextField(
                                    value = directTitle,
                                    onValueChange = { directTitle = it },
                                    label = { Text("Save title (optional)") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = {
                                            onStartDirectDownload(directUrl, directTitle, MediaKind.AUDIO)
                                            directUrl = ""
                                            directTitle = ""
                                        },
                                        enabled = directUrl.isNotBlank(),
                                        modifier = Modifier.weight(1f).testTag("download_as_music_button"),
                                    ) {
                                        Icon(Icons.Rounded.MusicNote, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Music")
                                    }
                                    Button(
                                        onClick = {
                                            onStartDirectDownload(directUrl, directTitle, MediaKind.VIDEO)
                                            directUrl = ""
                                            directTitle = ""
                                        },
                                        enabled = directUrl.isNotBlank(),
                                        modifier = Modifier.weight(1f).testTag("download_as_movie_button"),
                                    ) {
                                        Icon(Icons.Rounded.Movie, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Movie")
                                    }
                                }
                            }
                            "rss" -> {
                                Text(
                                    "Enter any public Podcast or audio/video RSS feed URL to browse episodes and download them for offline listening.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                OutlinedTextField(
                                    value = rssUrl,
                                    onValueChange = { rssUrl = it },
                                    label = { Text("RSS Feed URL (https://…/feed.xml)") },
                                    singleLine = true,
                                    leadingIcon = { Icon(Icons.Rounded.Podcasts, contentDescription = null) },
                                    modifier = Modifier.fillMaxWidth().testTag("rss_feed_input"),
                                )
                                Button(
                                    onClick = { onLoadPodcastFeed(rssUrl) },
                                    enabled = rssUrl.isNotBlank() && !isSearching,
                                    modifier = Modifier.fillMaxWidth().testTag("rss_fetch_button"),
                                ) {
                                    if (isSearching) {
                                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("Loading episodes…")
                                    } else {
                                        Icon(Icons.Rounded.RssFeed, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Load Feed Episodes")
                                    }
                                }
                            }
                        }
                        if (!searchError.isNullOrBlank()) {
                            Text(searchError, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                        }
                        Text(
                            "Tip: You can also share any direct media link from your browser straight to Bex. Only download media you have permission or a license to save.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            // Live Search / RSS Results
            if (searchResults.isNotEmpty()) {
                item {
                    SectionHeader(title = "Results (${searchResults.size})")
                }
                items(searchResults, key = { it.id }) { source ->
                    SourceResultCard(
                        item = source,
                        onDownload = { onDownloadSourceItem(source) },
                        onStream = { onStreamSourceItem(source) },
                    )
                }
            }

            // Keep the discovery page focused on results from the user's actual search.
        }

        // Download Queue Section
        if (showQueueOnly || downloads.isNotEmpty()) {
            item {
                SectionHeader(
                    title = "Download Queue (${downloads.size})",
                    actionLabel = if (downloads.any { it.status == "COMPLETED" || it.status == "FAILED" || it.status == "CANCELLED" }) "Clear done" else null,
                    onAction = onClearFinished,
                )
            }
            if (downloads.isEmpty()) {
                item {
                    Text(
                        "Your downloads will appear here with live progress, speed, and instant offline playback.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                items(downloads, key = { it.id }) { dl ->
                    DownloadQueueRow(
                        entity = dl,
                        onPlay = { onPlayCompletedDownload(dl) },
                        onRetry = { onRetryDownload(dl) },
                        onCancel = { onCancelDownload(dl.id) },
                        onDelete = { onDeleteDownload(dl, dl.status == "COMPLETED") },
                    )
                }
            }
        }
    }
}

@Composable
private fun SourceResultCard(
    item: DownloadSourceItem,
    onDownload: () -> Unit,
    onStream: () -> Unit,
) {
    val isAudio = item.kind == MediaKind.AUDIO
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp)),
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(
                        Brush.linearGradient(
                            if (isAudio) listOf(MaterialTheme.colorScheme.secondary.copy(alpha = 0.25f), MaterialTheme.colorScheme.tertiary.copy(alpha = 0.18f))
                            else listOf(MaterialTheme.colorScheme.primary.copy(alpha = 0.28f), MaterialTheme.colorScheme.secondary.copy(alpha = 0.18f))
                        )
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (isAudio) Icons.Rounded.AudioFile else Icons.Rounded.VideoFile,
                    contentDescription = null,
                    tint = if (isAudio) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp),
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    item.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    item.sourceLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    buildString {
                        append(item.creator)
                        if (item.formatBadge.isNotBlank()) append(" • ${item.formatBadge}")
                        if (item.durationText.isNotBlank()) append(" • ${item.durationText}")
                        if (item.sizeBytes > 0L) append(" • ${formatBytes(item.sizeBytes)}")
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            IconButton(onClick = onStream) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = "Stream ${item.title}", tint = MaterialTheme.colorScheme.onSurface)
            }
            if (item.downloadAllowed) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onDownload),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            Icons.Rounded.Download,
                            contentDescription = "Download ${item.title}",
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DownloadQueueRow(
    entity: DownloadEntity,
    onPlay: () -> Unit,
    onRetry: () -> Unit,
    onCancel: () -> Unit,
    onDelete: () -> Unit,
) {
    val isDownloading = entity.status == "DOWNLOADING" || entity.status == "QUEUED"
    val isCompleted = entity.status == "COMPLETED"
    val isFailed = entity.status == "FAILED" || entity.status == "CANCELLED"
    val progress = if (entity.totalBytes > 0L) {
        (entity.downloadedBytes.toFloat() / entity.totalBytes.toFloat()).coerceIn(0f, 1f)
    } else 0f

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
            .clickable(enabled = isCompleted, onClick = onPlay),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = when {
                        isCompleted -> Icons.Rounded.CheckCircle
                        isFailed -> Icons.Rounded.ErrorOutline
                        entity.kind == "AUDIO" -> Icons.Rounded.AudioFile
                        else -> Icons.Rounded.VideoFile
                    },
                    contentDescription = entity.status,
                    tint = when {
                        isCompleted -> MaterialTheme.colorScheme.tertiary
                        isFailed -> MaterialTheme.colorScheme.error
                        else -> MaterialTheme.colorScheme.secondary
                    },
                    modifier = Modifier.size(24.dp),
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(entity.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        when {
                            isCompleted -> "Saved to ${if (entity.kind == "AUDIO") "Music" else "Videos"} • ${formatBytes(entity.downloadedBytes)}"
                            isFailed -> entity.errorMessage ?: entity.status
                            entity.totalBytes > 0L -> "${(progress * 100).toInt()}% • ${formatBytes(entity.downloadedBytes)} / ${formatBytes(entity.totalBytes)}" +
                                if (entity.speedBytesPerSec > 0L) " • ${formatBytes(entity.speedBytesPerSec)}/s" else ""
                            else -> "Downloading • ${formatBytes(entity.downloadedBytes)}"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isFailed) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                when {
                    isCompleted -> {
                        IconButton(onClick = onPlay) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = "Play offline", tint = MaterialTheme.colorScheme.primary)
                        }
                        IconButton(onClick = onDelete) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete download", modifier = Modifier.size(20.dp))
                        }
                    }
                    isDownloading -> {
                        IconButton(onClick = onCancel) {
                            Icon(Icons.Rounded.Close, contentDescription = "Cancel download", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                    isFailed -> {
                        IconButton(onClick = onRetry) {
                            Icon(Icons.Rounded.Refresh, contentDescription = "Retry download", tint = MaterialTheme.colorScheme.secondary)
                        }
                        IconButton(onClick = onDelete) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove", modifier = Modifier.size(20.dp))
                        }
                    }
                }
            }
            if (isDownloading) {
                if (entity.totalBytes > 0L) {
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)),
                        color = MaterialTheme.colorScheme.secondary,
                        trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    )
                } else {
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)),
                        color = MaterialTheme.colorScheme.secondary,
                        trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    )
                }
            }
        }
    }
}
