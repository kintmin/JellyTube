package com.kintmin.presentation.ui.main.my_music

import com.kintmin.domain.listening_stats.model.DayPart
import com.kintmin.domain.listening_stats.model.ListenedAudioMediaKind
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes

data class MyMusicUiState(
    val isLoading: Boolean = true,
    val monthListened: Duration = Duration.ZERO,
    val monthAudioMediaCount: Int = 0,
    val audioMediaCountByKind: Map<ListenedAudioMediaKind, Int> = emptyMap(),
    val dayPartFavorites: List<DayPartFavoriteUiState> = emptyList(),
) {
    /** 들은 기록이 하나도 없다. 아직 듣지 않은 곡이 있는 것은 기록이 아니다. */
    val hasNoRecord: Boolean
        get() = !isLoading &&
            monthListened == Duration.ZERO &&
            countOf(ListenedAudioMediaKind.TOP) == 0 &&
            countOf(ListenedAudioMediaKind.STALE) == 0

    fun countOf(kind: ListenedAudioMediaKind): Int = audioMediaCountByKind[kind] ?: 0

    companion object {
        fun getMock() = MyMusicUiState(
            isLoading = false,
            monthListened = 12.hours + 34.minutes,
            monthAudioMediaCount = 87,
            audioMediaCountByKind = mapOf(
                ListenedAudioMediaKind.TOP to 50,
                ListenedAudioMediaKind.STALE to 23,
                ListenedAudioMediaKind.UNHEARD to 4,
            ),
            dayPartFavorites = listOf(
                DayPartFavoriteUiState(DayPart.DAWN, null, Duration.ZERO),
                DayPartFavoriteUiState(DayPart.MORNING, "출근길", 3.hours + 10.minutes),
                DayPartFavoriteUiState(DayPart.AFTERNOON, "집중할 때", 5.hours),
                DayPartFavoriteUiState(DayPart.EVENING, "즐겨찾기", 48.minutes),
            ),
        )
    }
}

/** 들은 것이 없는 시간대는 [playlistName] 이 없다. */
data class DayPartFavoriteUiState(
    val dayPart: DayPart,
    val playlistName: String?,
    val listened: Duration,
)
