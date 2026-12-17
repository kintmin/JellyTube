package com.kintmin.domain.listen_history.repository

import com.kintmin.domain.audio_media.model.AudioMedia
import com.kintmin.domain.listen_history.model.AudioMediaListening
import com.kintmin.domain.listen_history.model.ListenKey
import com.kintmin.domain.listen_history.model.ListenRecord
import com.kintmin.domain.listen_history.model.ListenedAudioMedia
import com.kintmin.domain.listen_history.model.ListenedPlaylist
import com.kintmin.domain.listen_history.model.ListeningSummary
import com.kintmin.domain.listen_history.model.ListeningWrite
import kotlinx.coroutines.flow.Flow

interface ListenHistoryRepository {

    suspend fun insertListen(write: ListeningWrite.Insert): Result<ListenKey?>

    suspend fun updateListened(key: ListenKey, listenedMillis: Long): Result<Unit>

    fun hasAnyRecordFlow(): Flow<Boolean>

    fun getSummaryFlow(startMillis: Long, endMillis: Long): Flow<ListeningSummary>

    fun getTopAudioMediaListFlow(startMillis: Long, endMillis: Long, limit: Int): Flow<List<ListenedAudioMedia>>

    fun getStaleAudioMediaListFlow(beforeMillis: Long): Flow<List<ListenedAudioMedia>>

    fun getUnheardAudioMediaListFlow(): Flow<List<AudioMedia>>

    fun getTopPlaylistListFlow(startMillis: Long, endMillis: Long, limit: Int): Flow<List<ListenedPlaylist>>

    fun getRecordListFlow(startMillis: Long, endMillis: Long): Flow<List<ListenRecord>>

    fun getAudioMediaListeningFlow(audioMediaId: Int): Flow<AudioMediaListening>
}
