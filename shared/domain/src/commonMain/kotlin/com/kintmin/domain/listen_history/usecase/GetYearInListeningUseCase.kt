package com.kintmin.domain.listen_history.usecase

import com.kintmin.domain.listen_history.model.YearInListening
import com.kintmin.domain.listen_history.repository.ListenHistoryRepository
import com.kintmin.domain.listen_history.rule.ListeningDigest
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.datetime.TimeZone

class GetYearInListeningUseCase constructor(
    private val listenHistoryRepository: ListenHistoryRepository,
) {

    operator fun invoke(year: Int, timeZone: TimeZone = TimeZone.currentSystemDefault()): Flow<YearInListening> {
        val start = ListeningDigest.yearStartMillis(year, timeZone)
        val end = ListeningDigest.yearStartMillis(year + 1, timeZone)
        return combine(
            listenHistoryRepository.getSummaryFlow(start, end),
            listenHistoryRepository.getTopAudioMediaListFlow(start, end, TOP_LIMIT),
            listenHistoryRepository.getTopPlaylistListFlow(start, end, TOP_LIMIT),
            listenHistoryRepository.getRecordListFlow(start, end),
        ) { summary, topAudioMedias, topPlaylists, records ->
            YearInListening(
                year = year,
                summary = summary,
                topAudioMedias = topAudioMedias,
                topPlaylists = topPlaylists,
                listenedByMonth = ListeningDigest.listenedByMonth(records, timeZone),
            )
        }
    }

    private companion object {
        const val TOP_LIMIT = 5
    }
}
