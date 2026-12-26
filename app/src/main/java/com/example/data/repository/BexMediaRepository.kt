package com.example.data.repository

import com.example.data.db.BexDao
import com.example.data.db.BookmarkEntity
import com.example.data.db.FavoriteEntity
import com.example.data.db.MountedRootEntity
import com.example.data.db.PlaylistEntity
import com.example.data.db.PlaylistEntryEntity
import com.example.data.db.RecentMediaEntity
import com.example.data.db.StreamBookmarkEntity
import com.example.data.model.BexMediaItem
import com.example.data.model.MediaKind
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class BexMediaRepository(private val dao: BexDao) {

    val recentMedia: Flow<List<BexMediaItem>> = dao.observeRecents().map { list ->
        list.map { it.toMediaItem() }
    }

    val favorites: Flow<List<FavoriteEntity>> = dao.observeFavorites()
    val playlists: Flow<List<PlaylistEntity>> = dao.observePlaylists()
    val allPlaylistEntries: Flow<List<PlaylistEntryEntity>> = dao.observeAllPlaylistEntries()
    val allBookmarks: Flow<List<BookmarkEntity>> = dao.observeAllBookmarks()
    val mountedRoots: Flow<List<MountedRootEntity>> = dao.observeMountedRoots()
    val streamBookmarks: Flow<List<StreamBookmarkEntity>> = dao.observeStreamBookmarks()

    suspend fun recordPlayed(item: BexMediaItem, positionMs: Long = item.lastPositionMs) {
        dao.upsertRecent(
            RecentMediaEntity(
                uri = item.uri,
                title = item.title,
                subtitle = item.subtitle,
                kind = item.kind.name,
                mimeType = item.mimeType,
                durationMs = item.durationMs,
                sizeBytes = item.sizeBytes,
                lastPositionMs = positionMs,
                isRemoteStream = item.isRemoteStream,
                lastPlayedAt = System.currentTimeMillis(),
            )
        )
    }

    suspend fun getSavedPosition(uri: String): Long = dao.getSavedPosition(uri) ?: 0L

    suspend fun savePosition(uri: String, positionMs: Long, durationMs: Long) {
        dao.updatePosition(uri, positionMs.coerceAtLeast(0L), durationMs.coerceAtLeast(0L), System.currentTimeMillis())
    }

    suspend fun removeRecent(uri: String) = dao.deleteRecent(uri)
    suspend fun clearRecents() = dao.clearRecents()

    suspend fun toggleFavorite(uri: String, title: String, kind: String, mimeType: String, sizeBytes: Long, isCurrentlyFav: Boolean) {
        if (isCurrentlyFav) {
            dao.deleteFavorite(uri)
        } else {
            dao.insertFavorite(
                FavoriteEntity(
                    uri = uri,
                    title = title,
                    kind = kind,
                    mimeType = mimeType,
                    sizeBytes = sizeBytes,
                    addedAt = System.currentTimeMillis(),
                )
            )
        }
    }

    suspend fun createPlaylist(name: String): Long {
        return dao.insertPlaylist(PlaylistEntity(name = name.trim()))
    }

    suspend fun deletePlaylist(id: Long) {
        dao.deleteEntriesForPlaylist(id)
        dao.deletePlaylist(id)
    }

    suspend fun addToPlaylist(playlistId: Long, item: BexMediaItem) {
        dao.insertPlaylistEntry(
            PlaylistEntryEntity(
                playlistId = playlistId,
                uri = item.uri,
                title = item.title,
                subtitle = item.subtitle,
                kind = item.kind.name,
                mimeType = item.mimeType,
                durationMs = item.durationMs,
                sizeBytes = item.sizeBytes,
                isRemoteStream = item.isRemoteStream,
            )
        )
    }

    suspend fun removeFromPlaylist(entryId: Long) = dao.deletePlaylistEntry(entryId)

    suspend fun addBookmark(mediaUri: String, mediaTitle: String, positionMs: Long, note: String) {
        dao.insertBookmark(
            BookmarkEntity(
                mediaUri = mediaUri,
                mediaTitle = mediaTitle,
                positionMs = positionMs,
                note = note.trim().ifEmpty { "Saved moment" },
            )
        )
    }

    suspend fun deleteBookmark(id: Long) = dao.deleteBookmark(id)

    suspend fun addMountedRoot(treeUri: String, displayName: String) {
        dao.upsertMountedRoot(MountedRootEntity(treeUri = treeUri, displayName = displayName))
    }

    suspend fun removeMountedRoot(treeUri: String) {
        dao.deleteMountedRoot(treeUri)
    }

    suspend fun addStreamBookmark(url: String, title: String, subtitle: String, kind: MediaKind) {
        dao.upsertStreamBookmark(
            StreamBookmarkEntity(
                url = url.trim(),
                title = title.trim().ifEmpty { url.substringAfterLast('/').ifEmpty { "Live Stream" } },
                subtitle = subtitle.trim().ifEmpty { "Custom Network Stream" },
                kind = kind.name,
            )
        )
    }

    suspend fun deleteStreamBookmark(url: String) = dao.deleteStreamBookmark(url)

    private fun RecentMediaEntity.toMediaItem(): BexMediaItem = BexMediaItem(
        uri = uri,
        title = title,
        subtitle = subtitle,
        kind = runCatching { MediaKind.valueOf(kind) }.getOrDefault(MediaKind.VIDEO),
        mimeType = mimeType,
        durationMs = durationMs,
        sizeBytes = sizeBytes,
        lastPositionMs = lastPositionMs,
        isRemoteStream = isRemoteStream,
        lastPlayedAt = lastPlayedAt,
    )

    companion object {
        // Real, publicly hosted open-source Creative Commons / adaptive test streams for immediate playback testing
        val openStreams: List<BexMediaItem> = listOf(
            BexMediaItem(
                uri = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/BigBuckBunny.mp4",
                title = "Big Buck Bunny",
                subtitle = "Open Movie • MP4 • Blender Foundation",
                kind = MediaKind.VIDEO,
                mimeType = "video/mp4",
                durationMs = 596_000L,
                isRemoteStream = true,
            ),
            BexMediaItem(
                uri = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/Sintel.mp4",
                title = "Sintel",
                subtitle = "Open Movie • HD MP4 • Blender Foundation",
                kind = MediaKind.VIDEO,
                mimeType = "video/mp4",
                durationMs = 888_000L,
                isRemoteStream = true,
            ),
            BexMediaItem(
                uri = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/TearsOfSteel.mp4",
                title = "Tears of Steel",
                subtitle = "Sci-Fi Open Short • MP4 • Blender Foundation",
                kind = MediaKind.VIDEO,
                mimeType = "video/mp4",
                durationMs = 734_000L,
                isRemoteStream = true,
            ),
            BexMediaItem(
                uri = "https://storage.googleapis.com/exoplayer-test-media-0/BigBuckBunny_320x180.mp4",
                title = "Big Buck Bunny (Compact)",
                subtitle = "Adaptive Test Stream • Low Bandwidth",
                kind = MediaKind.STREAM,
                mimeType = "video/mp4",
                durationMs = 596_000L,
                isRemoteStream = true,
            ),
            BexMediaItem(
                uri = "https://storage.googleapis.com/exoplayer-test-media-0/play.mp3",
                title = "ExoPlayer Audio Sample",
                subtitle = "Open Test Audio • MP3 Stream",
                kind = MediaKind.AUDIO,
                mimeType = "audio/mpeg",
                isRemoteStream = true,
            ),
        )
    }
}
