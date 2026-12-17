package com.kintmin.presentation.ui.year_in_listening

import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes

data class YearInListeningUiState(
    val year: Int,
    /** 올해보다 뒤로는 넘기지 않는다. */
    val hasNextYear: Boolean = false,
    val isLoading: Boolean = true,
    val listened: Duration = Duration.ZERO,
    val playCount: Int = 0,
    val audioMediaCount: Int = 0,
    /** 1월부터 12월까지. */
    val listenedByMonth: List<Duration> = List(12) { Duration.ZERO },
    val topAudioMedias: List<YearTopItemUiState> = emptyList(),
    val topPlaylists: List<YearTopItemUiState> = emptyList(),
) {
    val hasNoRecord: Boolean get() = !isLoading && playCount == 0

    companion object {
        fun getMock() = YearInListeningUiState(
            year = 2026,
            hasNextYear = false,
            isLoading = false,
            listened = 312.hours + 20.minutes,
            playCount = 5_420,
            audioMediaCount = 640,
            listenedByMonth = List(12) { ((it * 7) % 12 + 3).hours },
            topAudioMedias = List(5) { YearTopItemUiState("곡 제목 ${it + 1}", "${120 - it * 15}회", null) },
            topPlaylists = List(3) { YearTopItemUiState("플레이리스트 ${it + 1}", "${40 - it * 9}시간 0분", null) },
        )
    }
}

data class YearTopItemUiState(
    val name: String,
    val valueText: String,
    val imageFileFullPath: String?,
)
