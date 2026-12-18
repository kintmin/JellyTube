package com.kintmin.data.repository_impl

import com.kintmin.data.local_datastore.DatastoreUtil
import com.kintmin.data.local_datastore.PreferencesKey
import com.kintmin.data.local_db.dao.PlaylistTrackDao
import com.kintmin.data.local_db.dao_facade.AudioMediaFacade
import com.kintmin.data.local_db.mapper.toDomain
import com.kintmin.data.local_file.FileManager
import com.kintmin.domain.audio_track.model.AddedAudioTrack
import com.kintmin.domain.audio_track.model.AudioTrackAggregate
import com.kintmin.domain.audio_track.model.PlaylistTrackAggregate
import com.kintmin.domain.audio_track.repository.AudioTrackRepository
import com.kintmin.domain.common.suspendRunCatching
import com.kintmin.domain.playlist.model.Playlist
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class AudioTrackRepositoryImpl constructor(
    private val audioMediaFacade: AudioMediaFacade,
    private val playlistTrackDao: PlaylistTrackDao,
    private val fileManager: FileManager,
    private val datastoreUtil: DatastoreUtil,
) : AudioTrackRepository {

    override suspend fun addCustomAudioTrack(
        playlistId: Int,
        audioMediaIdList: List<Int>,
        shouldInsertAtTop: Boolean,
    ): Result<AddedAudioTrack> = withContext(Dispatchers.IO) {
        suspendRunCatching {
            AddedAudioTrack(unlinkedAudioMediaCount = audioMediaFacade.addTrack(playlistId, audioMediaIdList, shouldInsertAtTop))
        }
    }

    /** 비밀 플레이리스트에서 빼는 것과 담는 것을 한 번에 한다. */
    override suspend fun releaseFromSecretAndAddTrack(
        playlistId: Int,
        audioMediaIdList: List<Int>,
        shouldInsertAtTop: Boolean,
    ): Result<Unit> = withContext(Dispatchers.IO) {
        suspendRunCatching<Unit> {
            audioMediaFacade.releaseFromSecretAndAddTrack(playlistId, audioMediaIdList, shouldInsertAtTop)
        }
    }

    override suspend fun deleteCustomAudioTrack(
        playlistId: Int,
        audioMediaIdList: List<Int>
    ): Result<Unit> = withContext(Dispatchers.IO) {
        suspendRunCatching<Unit> {
            audioMediaFacade.deleteTrack(playlistId, audioMediaIdList)
        }
    }

    override fun getPlaylistTrackAggregateFlow(playlistId: Int, audioMediaId: Int): Flow<PlaylistTrackAggregate> {
        // 관찰 도중 해당 트랙이 플레이리스트에서 제거되면 쿼리가 0행을 반환한다.
        // 이 삭제 순간의 null emission 은 흘려보낸다 (flatMapLatest 가 곧 재시작).
        return playlistTrackDao.getPlaylistTrackFullFlow(playlistId, audioMediaId)
            .filterNotNull()
            .map { it.toDomain(fileManager).getOrThrow() }
    }

    override fun getAudioTrackAggregateListFlow(playlistId: Int): Flow<List<AudioTrackAggregate>> {
        return playlistTrackDao.getPlaylistTrackWithMediaListFlow(playlistId).map { list ->
            list.map {
                it.toDomain(fileManager).getOrThrow()
            }
        }
    }

    override fun getPlaylistIdListFlow(audioMediaId: Int): Flow<List<Int>> {
        return playlistTrackDao.getPlaylistIdListFlow(audioMediaId)
    }

    override fun getSecretAudioMediaIdListFlow(): Flow<List<Int>> = playlistTrackDao.getSecretAudioMediaIdListFlow()

    override suspend fun getFirstLandedPlaylist(audioMediaId: Int): Result<Playlist?> = withContext(Dispatchers.IO) {
        suspendRunCatching {
            playlistTrackDao.getFirstLandedPlaylist(audioMediaId)?.toDomain(fileManager)?.getOrThrow()
        }
    }

    /** 미분류 동기화에 영향을 주지 않는 전용 경로다. */
    override suspend fun setFavorite(audioMediaId: Int, isFavorite: Boolean): Result<Unit> =
        withContext(Dispatchers.IO) {
            suspendRunCatching {
                audioMediaFacade.setFavorite(audioMediaId, isFavorite)
            }
        }

    override suspend fun getPlaylistTrackCount(playlistId: Int): Result<Int> {
        return withContext(Dispatchers.IO) {
            suspendRunCatching {
                playlistTrackDao.getPlaylistTrackCount(playlistId)
            }
        }
    }


    override suspend fun updateTrackSequence(playlistId: Int, audioMediaId: Int, oldSequence: Int, newSequence: Int): Result<Unit> {
        return withContext(Dispatchers.IO) {
            suspendRunCatching {
                audioMediaFacade.updateTrackSequence(playlistId, audioMediaId, oldSequence, newSequence)
            }
        }
    }

    /** [orderedAudioMediaIds] 는 재생목록의 곡을 모두 담아야 한다. */
    override suspend fun reorderTracks(playlistId: Int, orderedAudioMediaIds: List<Int>): Result<Unit> =
        withContext(Dispatchers.IO) {
            suspendRunCatching { audioMediaFacade.reorderTracks(playlistId, orderedAudioMediaIds) }
        }

    override fun getShouldInsertAtTopOnDownloadFlow(): Flow<Boolean> {
        return datastoreUtil.getData(PreferencesKey.ShouldInsertAtTopOnDownload).map {
            it ?: false
        }
    }

    override suspend fun updateShouldInsertAtTopOnDownload(value: Boolean): Result<Unit> {
        return datastoreUtil.updateData(PreferencesKey.ShouldInsertAtTopOnDownload, value)
    }

    override fun getPlaylistIdOnDownloadFlow(): Flow<Int?> {
        return datastoreUtil.getData(PreferencesKey.PlaylistIdOnDownload)
    }

    override suspend fun updatePlaylistIdOnDownload(playlistId: Int): Result<Unit> {
        return datastoreUtil.updateData(PreferencesKey.PlaylistIdOnDownload, playlistId)
    }
}
