package com.example.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "recent_media")
data class RecentMediaEntity(
    @PrimaryKey val uri: String,
    val title: String,
    val subtitle: String,
    val kind: String,
    val mimeType: String,
    val durationMs: Long,
    val sizeBytes: Long,
    val lastPositionMs: Long,
    val isRemoteStream: Boolean,
    val lastPlayedAt: Long,
)

@Entity(tableName = "favorites")
data class FavoriteEntity(
    @PrimaryKey val uri: String,
    val title: String,
    val kind: String, // MEDIA or FILE
    val mimeType: String,
    val sizeBytes: Long,
    val addedAt: Long,
)

@Entity(tableName = "playlists")
data class PlaylistEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "playlist_entries")
data class PlaylistEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val playlistId: Long,
    val uri: String,
    val title: String,
    val subtitle: String,
    val kind: String,
    val mimeType: String,
    val durationMs: Long,
    val sizeBytes: Long,
    val isRemoteStream: Boolean,
    val addedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "media_bookmarks")
data class BookmarkEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val mediaUri: String,
    val mediaTitle: String,
    val positionMs: Long,
    val note: String,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "mounted_roots")
data class MountedRootEntity(
    @PrimaryKey val treeUri: String,
    val displayName: String,
    val addedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "stream_bookmarks")
data class StreamBookmarkEntity(
    @PrimaryKey val url: String,
    val title: String,
    val subtitle: String,
    val kind: String, // VIDEO, AUDIO, STREAM
    val addedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "downloads")
data class DownloadEntity(
    @PrimaryKey val id: String,
    val url: String,
    val title: String,
    val fileName: String,
    val localPath: String,
    val kind: String, // AUDIO, VIDEO, FILE
    val sourceLabel: String,
    val status: String, // QUEUED, DOWNLOADING, COMPLETED, FAILED, CANCELLED
    val downloadedBytes: Long = 0L,
    val totalBytes: Long = -1L,
    val speedBytesPerSec: Long = 0L,
    val errorMessage: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
)
