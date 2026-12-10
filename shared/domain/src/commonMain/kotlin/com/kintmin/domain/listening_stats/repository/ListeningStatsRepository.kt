package com.kintmin.domain.listening_stats.repository

import com.kintmin.domain.audio_media.model.AudioMedia
import com.kintmin.domain.listening_stats.model.ListenKey
import com.kintmin.domain.listening_stats.model.ListenRecord
import com.kintmin.domain.listening_stats.model.ListenedAudioMedia
import com.kintmin.domain.listening_stats.model.ListenedPlaylist
import com.kintmin.domain.listening_stats.model.ListeningSummary
import com.kintmin.domain.listening_stats.model.ListeningWrite
import kotlinx.coroutines.flow.Flow

/** 읽는 쪽의 구간은 모두 `[startMillis, endMillis)` 이고, 비밀 곡의 기록은 나오지 않는다. */
interface ListeningStatsRepository {

    /** 곡이 이미 지워졌으면 적지 않고 null. */
    suspend fun insertListen(write: ListeningWrite.Insert): Result<ListenKey?>

    suspend fun updateListened(key: ListenKey, listenedMillis: Long): Result<Unit>

    fun hasAnyRecordFlow(): Flow<Boolean>

    fun getSummaryFlow(startMillis: Long, endMillis: Long): Flow<ListeningSummary>

    /** 많이 들은 순. 횟수가 같으면 오래 들은 곡이 앞이다. */
    fun getTopAudioMediaListFlow(startMillis: Long, endMillis: Long, limit: Int): Flow<List<ListenedAudioMedia>>

    /** 들은 적은 있지만 [beforeMillis] 뒤로는 듣지 않은 곡. 가장 최근에 들은 곡이 앞이다. */
    fun getStaleAudioMediaListFlow(beforeMillis: Long): Flow<List<ListenedAudioMedia>>

    /** 한 번도 듣지 않은 곡. 최근에 받은 곡이 앞이다. */
    fun getUnheardAudioMediaListFlow(): Flow<List<AudioMedia>>

    fun getTopPlaylistListFlow(startMillis: Long, endMillis: Long, limit: Int): Flow<List<ListenedPlaylist>>

    fun getRecordListFlow(startMillis: Long, endMillis: Long): Flow<List<ListenRecord>>
}
