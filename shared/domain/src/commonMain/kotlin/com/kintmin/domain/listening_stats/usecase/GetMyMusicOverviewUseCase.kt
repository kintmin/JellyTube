package com.kintmin.domain.listening_stats.usecase

import com.kintmin.domain.extension.startOfDayMillis
import com.kintmin.domain.extension.todayLocalDate
import com.kintmin.domain.listening_stats.ListeningDigest
import com.kintmin.domain.listening_stats.model.ListenedAudioMediaKind
import com.kintmin.domain.listening_stats.model.ListenedPlaylist
import com.kintmin.domain.listening_stats.model.MyMusicOverview
import com.kintmin.domain.listening_stats.repository.ListeningStatsRepository
import com.kintmin.domain.playlist.repository.PlaylistRepository
import com.kintmin.domain.step.model.YearMonth
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone

class GetMyMusicOverviewUseCase constructor(
    private val listeningStatsRepository: ListeningStatsRepository,
    private val playlistRepository: PlaylistRepository,
    private val getListenedAudioMediaListUseCase: GetListenedAudioMediaListUseCase,
) {

    operator fun invoke(
        timeZone: TimeZone = TimeZone.currentSystemDefault(),
        today: LocalDate = todayLocalDate(timeZone),
    ): Flow<MyMusicOverview> {
        val month = YearMonth.from(today)
        val recentStart = ListeningDigest.recentStartMillis(today, timeZone)
        val dayEnd = ListeningDigest.dayEndMillis(today, timeZone)

        val countByKind = combine(
            ListenedAudioMediaKind.entries.map { kind ->
                getListenedAudioMediaListUseCase(kind, timeZone, today)
            }
        ) { lists -> ListenedAudioMediaKind.entries.zip(lists.map { it.size }).toMap() }

        return combine(
            listeningStatsRepository.hasAnyRecordFlow(),
            listeningStatsRepository.getSummaryFlow(
                startMillis = month.atDay(1).startOfDayMillis(timeZone),
                endMillis = month.plusMonths(1).atDay(1).startOfDayMillis(timeZone),
            ),
            countByKind,
            listeningStatsRepository.getRecordListFlow(recentStart, dayEnd),
            playlistRepository.getAllPlaylistFlow(),
        ) { hasAnyRecord, monthSummary, counts, records, playlists ->
            val playlistById = playlists.associateBy { it.id }
            MyMusicOverview(
                hasAnyRecord = hasAnyRecord,
                monthSummary = monthSummary,
                audioMediaCountByKind = counts,
                // 목록에 없는 플레이리스트를 먼저 뺀다. 고른 뒤에 빼면 그 시간대가 통째로 빈다.
                favoriteByDayPart = ListeningDigest
                    .favoritePlaylistByDayPart(records.filter { it.playlistId in playlistById }, timeZone)
                    .mapValues { (_, favorite) ->
                        ListenedPlaylist(playlistById.getValue(favorite.first), favorite.second, playCount = 0)
                    },
            )
        }
    }
}
