package com.kintmin.domain.playlist.repository

import com.kintmin.domain.playlist.model.Playlist
import com.kintmin.domain.playlist.model.PlaylistType
import com.kintmin.domain.playlist.model.PlaylistViewMode
import kotlinx.coroutines.flow.Flow

interface PlaylistRepository {
    suspend fun ensureSystemPlaylists(): Result<Unit>

    suspend fun addPlaylist(title: String, type: PlaylistType): Result<Int>

    suspend fun getPlaylist(playlistId: Int): Result<Playlist>

    fun getGeneralPlaylistFlow(): Flow<List<Playlist>>
    fun getSecretPlaylistFlow(): Flow<List<Playlist>>
    fun getPlaylistFlow(playlistId: Int): Flow<Playlist>

    suspend fun updatePlaylist(
        id: Int,
        name: String? = null,
        description: String? = null,
        imageFileFullPath: String? = null,
        audioMediaCount: Int? = null,
        rawTotalDuration: Long? = null,
    ): Result<Unit>

    suspend fun setCustomPlaylistImage(id: Int, imageData: ByteArray): Result<Unit>

    suspend fun resetPlaylistImage(id: Int): Result<Unit>

    suspend fun deletePlaylist(id: Int): Result<Unit>

    suspend fun updatePlaylistSequences(orderedPlaylistIds: List<Int>): Result<Unit>

    fun getPlaylistViewModeFlow(): Flow<PlaylistViewMode>
    suspend fun updatePlaylistViewMode(value: PlaylistViewMode): Result<Unit>
}