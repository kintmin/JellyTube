package com.kintmin.domain.listening_stats.repository

import com.kintmin.domain.audio_media.model.AudioMedia
import com.kintmin.domain.listening_stats.model.ListenKey
import com.kintmin.domain.listening_stats.model.ListenRecord
import com.kintmin.domain.listening_stats.model.ListenedAudioMedia
import com.kintmin.domain.listening_stats.model.ListenedPlaylist
import com.kintmin.domain.listening_stats.model.ListeningSummary
import com.kintmin.domain.listening_stats.model.ListeningWrite
import kotlinx.coroutines.flow.Flow

interface ListeningStatsRepository {

    suspend fun insertListen(write: ListeningWrite.Insert): Result<ListenKey?>

    suspend fun updateListened(key: ListenKey, listenedMillis: Long): Result<Unit>

    fun hasAnyRecordFlow(): Flow<Boolean>

    fun getSummaryFlow(startMillis: Long, endMillis: Long): Flow<ListeningSummary>

    fun getTopAudioMediaListFlow(startMillis: Long, endMillis: Long, limit: Int): Flow<List<ListenedAudioMedia>>

    fun getStaleAudioMediaListFlow(beforeMillis: Long): Flow<List<ListenedAudioMedia>>

    fun getUnheardAudioMediaListFlow(): Flow<List<AudioMedia>>

    fun getTopPlaylistListFlow(startMillis: Long, endMillis: Long, limit: Int): Flow<List<ListenedPlaylist>>

    fun getRecordListFlow(startMillis: Long, endMillis: Long): Flow<List<ListenRecord>>
}
