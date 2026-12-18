package com.kintmin.domain.audio_track.repository

import com.kintmin.domain.audio_track.model.AddedAudioTrack
import com.kintmin.domain.audio_track.model.AudioTrackAggregate
import com.kintmin.domain.audio_track.model.PlaylistTrackAggregate
import com.kintmin.domain.playlist.model.Playlist
import kotlinx.coroutines.flow.Flow

interface AudioTrackRepository {

    suspend fun addCustomAudioTrack(playlistId: Int, audioMediaIdList: List<Int>, shouldInsertAtTop: Boolean = false): Result<AddedAudioTrack>

    suspend fun releaseFromSecretAndAddTrack(playlistId: Int, audioMediaIdList: List<Int>, shouldInsertAtTop: Boolean = false): Result<Unit>

    suspend fun deleteCustomAudioTrack(playlistId: Int, audioMediaIdList: List<Int>): Result<Unit>

    fun getPlaylistTrackAggregateFlow(playlistId: Int, audioMediaId: Int): Flow<PlaylistTrackAggregate>
    fun getAudioTrackAggregateListFlow(playlistId: Int): Flow<List<AudioTrackAggregate>>

    fun getPlaylistIdListFlow(audioMediaId: Int): Flow<List<Int>>

    fun getSecretAudioMediaIdListFlow(): Flow<List<Int>>

    suspend fun getFirstLandedPlaylist(audioMediaId: Int): Result<Playlist?>

    suspend fun setFavorite(audioMediaId: Int, isFavorite: Boolean): Result<Unit>

    suspend fun getPlaylistTrackCount(playlistId: Int): Result<Int>

    suspend fun updateTrackSequence(playlistId: Int, audioMediaId: Int, oldSequence: Int, newSequence: Int): Result<Unit>

    suspend fun reorderTracks(playlistId: Int, orderedAudioMediaIds: List<Int>): Result<Unit>

    fun getShouldInsertAtTopOnDownloadFlow(): Flow<Boolean>
    suspend fun updateShouldInsertAtTopOnDownload(value: Boolean): Result<Unit>
    fun getPlaylistIdOnDownloadFlow(): Flow<Int?>
    suspend fun updatePlaylistIdOnDownload(playlistId: Int): Result<Unit>
}