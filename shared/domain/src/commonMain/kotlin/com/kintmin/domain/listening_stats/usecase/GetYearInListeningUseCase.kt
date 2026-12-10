package com.kintmin.domain.listening_stats.usecase

import com.kintmin.domain.listening_stats.ListeningDigest
import com.kintmin.domain.listening_stats.model.YearInListening
import com.kintmin.domain.listening_stats.repository.ListeningStatsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.datetime.TimeZone

class GetYearInListeningUseCase constructor(
    private val listeningStatsRepository: ListeningStatsRepository,
) {

    operator fun invoke(year: Int, timeZone: TimeZone = TimeZone.currentSystemDefault()): Flow<YearInListening> {
        val start = ListeningDigest.yearStartMillis(year, timeZone)
        val end = ListeningDigest.yearStartMillis(year + 1, timeZone)
        return combine(
            listeningStatsRepository.getSummaryFlow(start, end),
            listeningStatsRepository.getTopAudioMediaListFlow(start, end, TOP_LIMIT),
            listeningStatsRepository.getTopPlaylistListFlow(start, end, TOP_LIMIT),
            listeningStatsRepository.getRecordListFlow(start, end),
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
