package com.kintmin.domain.listen_history.usecase

import com.kintmin.domain.common.startOfDayMillis
import com.kintmin.domain.common.todayLocalDate
import com.kintmin.domain.listen_history.model.ListenedAudioMediaKind
import com.kintmin.domain.listen_history.model.ListenedPlaylist
import com.kintmin.domain.listen_history.model.MyMusicOverview
import com.kintmin.domain.listen_history.repository.ListenHistoryRepository
import com.kintmin.domain.listen_history.rule.ListeningDigest
import com.kintmin.domain.playlist.repository.PlaylistRepository
import com.kintmin.domain.step_count.model.YearMonth
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone

class GetMyMusicOverviewUseCase constructor(
    private val listenHistoryRepository: ListenHistoryRepository,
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
            listenHistoryRepository.hasAnyRecordFlow(),
            listenHistoryRepository.getSummaryFlow(
                startMillis = month.atDay(1).startOfDayMillis(timeZone),
                endMillis = month.plusMonths(1).atDay(1).startOfDayMillis(timeZone),
            ),
            countByKind,
            listenHistoryRepository.getRecordListFlow(recentStart, dayEnd),
            playlistRepository.getGeneralPlaylistFlow(),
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
