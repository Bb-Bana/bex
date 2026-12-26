package com.example.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface BexDao {
    // Recents & resume playback
    @Query("SELECT * FROM recent_media ORDER BY lastPlayedAt DESC LIMIT 30")
    fun observeRecents(): Flow<List<RecentMediaEntity>>

    @Query("SELECT lastPositionMs FROM recent_media WHERE uri = :uri LIMIT 1")
    suspend fun getSavedPosition(uri: String): Long?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRecent(entity: RecentMediaEntity)

    @Query("UPDATE recent_media SET lastPositionMs = :positionMs, durationMs = :durationMs, lastPlayedAt = :now WHERE uri = :uri")
    suspend fun updatePosition(uri: String, positionMs: Long, durationMs: Long, now: Long)

    @Query("DELETE FROM recent_media WHERE uri = :uri")
    suspend fun deleteRecent(uri: String)

    @Query("DELETE FROM recent_media")
    suspend fun clearRecents()

    // Favorites
    @Query("SELECT * FROM favorites ORDER BY addedAt DESC")
    fun observeFavorites(): Flow<List<FavoriteEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFavorite(entity: FavoriteEntity)

    @Query("DELETE FROM favorites WHERE uri = :uri")
    suspend fun deleteFavorite(uri: String)

    // Playlists
    @Query("SELECT * FROM playlists ORDER BY createdAt DESC")
    fun observePlaylists(): Flow<List<PlaylistEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlaylist(entity: PlaylistEntity): Long

    @Query("DELETE FROM playlists WHERE id = :id")
    suspend fun deletePlaylist(id: Long)

    @Query("DELETE FROM playlist_entries WHERE playlistId = :playlistId")
    suspend fun deleteEntriesForPlaylist(playlistId: Long)

    @Query("SELECT * FROM playlist_entries ORDER BY addedAt ASC")
    fun observeAllPlaylistEntries(): Flow<List<PlaylistEntryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlaylistEntry(entity: PlaylistEntryEntity)

    @Query("DELETE FROM playlist_entries WHERE id = :id")
    suspend fun deletePlaylistEntry(id: Long)

    // Timestamped bookmarks
    @Query("SELECT * FROM media_bookmarks ORDER BY createdAt DESC")
    fun observeAllBookmarks(): Flow<List<BookmarkEntity>>

    @Query("SELECT * FROM media_bookmarks WHERE mediaUri = :mediaUri ORDER BY positionMs ASC")
    fun observeBookmarksForMedia(mediaUri: String): Flow<List<BookmarkEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBookmark(entity: BookmarkEntity)

    @Query("DELETE FROM media_bookmarks WHERE id = :id")
    suspend fun deleteBookmark(id: Long)

    // Mounted SAF folder roots
    @Query("SELECT * FROM mounted_roots ORDER BY addedAt DESC")
    fun observeMountedRoots(): Flow<List<MountedRootEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMountedRoot(entity: MountedRootEntity)

    @Query("DELETE FROM mounted_roots WHERE treeUri = :treeUri")
    suspend fun deleteMountedRoot(treeUri: String)

    // Saved stream bookmarks
    @Query("SELECT * FROM stream_bookmarks ORDER BY addedAt DESC")
    fun observeStreamBookmarks(): Flow<List<StreamBookmarkEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertStreamBookmark(entity: StreamBookmarkEntity)

    @Query("DELETE FROM stream_bookmarks WHERE url = :url")
    suspend fun deleteStreamBookmark(url: String)

    // Downloads manager
    @Query("SELECT * FROM downloads ORDER BY createdAt DESC")
    fun observeDownloads(): Flow<List<DownloadEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDownload(entity: DownloadEntity)

    @Query("UPDATE downloads SET status = :status, downloadedBytes = :downloadedBytes, totalBytes = :totalBytes, speedBytesPerSec = :speed, errorMessage = :error, updatedAt = :now WHERE id = :id")
    suspend fun updateDownloadProgress(
        id: String,
        status: String,
        downloadedBytes: Long,
        totalBytes: Long,
        speed: Long,
        error: String?,
        now: Long = System.currentTimeMillis(),
    )

    @Query("UPDATE downloads SET fileName = :fileName, localPath = :localPath, status = :status, downloadedBytes = :downloadedBytes, totalBytes = :totalBytes, speedBytesPerSec = 0, errorMessage = NULL, updatedAt = :now WHERE id = :id")
    suspend fun completeDownload(
        id: String,
        fileName: String,
        localPath: String,
        status: String,
        downloadedBytes: Long,
        totalBytes: Long,
        now: Long = System.currentTimeMillis(),
    )

    @Query("DELETE FROM downloads WHERE id = :id")
    suspend fun deleteDownload(id: String)

    @Query("DELETE FROM downloads WHERE status IN ('COMPLETED', 'FAILED', 'CANCELLED')")
    suspend fun clearFinishedDownloads()
}
