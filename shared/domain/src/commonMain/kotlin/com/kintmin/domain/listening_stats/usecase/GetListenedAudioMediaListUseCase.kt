package com.kintmin.domain.listening_stats.usecase

import com.kintmin.domain.audio_media.model.AudioMedia
import com.kintmin.domain.extension.todayLocalDate
import com.kintmin.domain.listening_stats.ListeningDigest
import com.kintmin.domain.listening_stats.model.ListenedAudioMediaKind
import com.kintmin.domain.listening_stats.repository.ListeningStatsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone

/** 들은 적이 없는 곡은 [playCount] 가 0 이고 [lastListenedTime] 이 없다. */
data class MyMusicAudioMedia(
    val audioMedia: AudioMedia,
    val playCount: Int,
    val lastListenedTime: LocalDateTime?,
)

class GetListenedAudioMediaListUseCase constructor(
    private val listeningStatsRepository: ListeningStatsRepository,
) {

    operator fun invoke(
        kind: ListenedAudioMediaKind,
        timeZone: TimeZone = TimeZone.currentSystemDefault(),
        today: LocalDate = todayLocalDate(timeZone),
    ): Flow<List<MyMusicAudioMedia>> {
        val recentStart = ListeningDigest.recentStartMillis(today, timeZone)
        return when (kind) {
            ListenedAudioMediaKind.TOP -> listeningStatsRepository.getTopAudioMediaListFlow(
                startMillis = recentStart,
                endMillis = ListeningDigest.dayEndMillis(today, timeZone),
                limit = ListeningDigest.TOP_AUDIO_MEDIA_LIMIT,
            ).map { list -> list.map { MyMusicAudioMedia(it.audioMedia, it.playCount, it.lastListenedTime) } }

            ListenedAudioMediaKind.STALE -> listeningStatsRepository.getStaleAudioMediaListFlow(beforeMillis = recentStart)
                .map { list -> list.map { MyMusicAudioMedia(it.audioMedia, it.playCount, it.lastListenedTime) } }

            ListenedAudioMediaKind.UNHEARD -> listeningStatsRepository.getUnheardAudioMediaListFlow()
                .map { list -> list.map { MyMusicAudioMedia(it, playCount = 0, lastListenedTime = null) } }
        }
    }
}
