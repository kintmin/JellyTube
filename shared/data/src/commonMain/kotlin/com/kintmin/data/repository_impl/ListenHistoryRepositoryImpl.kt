package com.kintmin.data.repository_impl

import com.kintmin.data.local_db.dao.ListenEventDao
import com.kintmin.data.local_db.mapper.toDomain
import com.kintmin.data.local_db.model.ListenedAudioMediaDto
import com.kintmin.data.local_file.FileManager
import com.kintmin.domain.audio_media.model.AudioMedia
import com.kintmin.domain.common.suspendRunCatching
import com.kintmin.domain.common.toLocalDateTime
import com.kintmin.domain.listen_history.model.AudioMediaListening
import com.kintmin.domain.listen_history.model.ListenKey
import com.kintmin.domain.listen_history.model.ListenRecord
import com.kintmin.domain.listen_history.model.ListenedAudioMedia
import com.kintmin.domain.listen_history.model.ListenedPlaylist
import com.kintmin.domain.listen_history.model.ListeningSummary
import com.kintmin.domain.listen_history.model.ListeningWrite
import com.kintmin.domain.listen_history.repository.ListenHistoryRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlin.time.Duration.Companion.milliseconds

/** 읽는 쪽의 구간은 모두 `[startMillis, endMillis)` 이고, 곡 하나의 기록을 빼면 비밀 곡의 기록은 나오지 않는다. */
class ListenHistoryRepositoryImpl constructor(
    private val listenEventDao: ListenEventDao,
    private val fileManager: FileManager,
) : ListenHistoryRepository {

    /** 곡이 이미 지워졌으면 적지 않고 null. */
    override suspend fun insertListen(write: ListeningWrite.Insert): Result<ListenKey?> =
        withContext(Dispatchers.IO) {
            suspendRunCatching {
                listenEventDao.insertNew(
                    audioMediaId = write.audioMediaId,
                    playlistId = write.playlistId,
                    startedAt = write.startedAtMillis,
                    listenedMs = write.listenedMillis,
                    startReason = write.startReason.name,
                )?.let { ListenKey(it.id, it.startedAt) }
            }
        }

    override suspend fun updateListened(key: ListenKey, listenedMillis: Long): Result<Unit> =
        withContext(Dispatchers.IO) {
            suspendRunCatching { listenEventDao.updateListened(key.id, key.startedAtMillis, listenedMillis) }
        }

    override fun hasAnyRecordFlow(): Flow<Boolean> = listenEventDao.hasAnyRecordFlow().flowOn(Dispatchers.IO)

    override fun getSummaryFlow(startMillis: Long, endMillis: Long): Flow<ListeningSummary> =
        listenEventDao.getSummaryFlow(startMillis, endMillis)
            .map { ListeningSummary(it.listenedMs.milliseconds, it.playCount, it.audioMediaCount) }
            .flowOn(Dispatchers.IO)

    override fun getTopAudioMediaListFlow(
        startMillis: Long,
        endMillis: Long,
        limit: Int,
    ): Flow<List<ListenedAudioMedia>> =
        listenEventDao.getTopAudioMediaListFlow(startMillis, endMillis, limit)
            .map { list -> list.map { it.toListenedAudioMedia() } }
            .flowOn(Dispatchers.IO)

    override fun getStaleAudioMediaListFlow(beforeMillis: Long): Flow<List<ListenedAudioMedia>> =
        listenEventDao.getStaleAudioMediaListFlow(beforeMillis)
            .map { list -> list.map { it.toListenedAudioMedia() } }
            .flowOn(Dispatchers.IO)

    override fun getUnheardAudioMediaListFlow(): Flow<List<AudioMedia>> =
        listenEventDao.getUnheardAudioMediaListFlow()
            .map { list -> list.map { it.toDomain(fileManager).getOrThrow() } }
            .flowOn(Dispatchers.IO)

    override fun getTopPlaylistListFlow(startMillis: Long, endMillis: Long, limit: Int): Flow<List<ListenedPlaylist>> =
        listenEventDao.getTopPlaylistListFlow(startMillis, endMillis, limit)
            .map { list ->
                list.map {
                    ListenedPlaylist(
                        playlist = it.playlist.toDomain(fileManager).getOrThrow(),
                        listened = it.listenedMs.milliseconds,
                        playCount = it.playCount,
                    )
                }
            }
            .flowOn(Dispatchers.IO)

    override fun getRecordListFlow(startMillis: Long, endMillis: Long): Flow<List<ListenRecord>> =
        listenEventDao.getRecordListFlow(startMillis, endMillis)
            .map { list -> list.map { ListenRecord(it.startedAt, it.playlistId, it.listenedMs) } }
            .flowOn(Dispatchers.IO)

    override fun getAudioMediaListeningFlow(audioMediaId: Int): Flow<AudioMediaListening> =
        listenEventDao.getAudioMediaListeningFlow(audioMediaId)
            .map { AudioMediaListening(playCount = it.playCount, listened = it.listenedMs.milliseconds) }
            .flowOn(Dispatchers.IO)

    private fun ListenedAudioMediaDto.toListenedAudioMedia() = ListenedAudioMedia(
        audioMedia = audioMedia.toDomain(fileManager).getOrThrow(),
        playCount = playCount,
        lastListenedTime = lastStartedAt.toLocalDateTime(),
    )
}
