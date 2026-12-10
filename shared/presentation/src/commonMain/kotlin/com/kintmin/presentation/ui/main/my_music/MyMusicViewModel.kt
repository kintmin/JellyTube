package com.kintmin.presentation.ui.main.my_music

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kintmin.domain.listening_stats.model.DayPart
import com.kintmin.domain.listening_stats.model.MyMusicOverview
import com.kintmin.domain.listening_stats.usecase.GetMyMusicOverviewUseCase
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlin.time.Duration

class MyMusicViewModel constructor(
    private val getMyMusicOverviewUseCase: GetMyMusicOverviewUseCase,
) : ViewModel() {

    // 기간은 모으기 시작할 때의 오늘로 정해진다. 탭을 다시 볼 때 새로 시작해야 날이 바뀐 뒤에도 맞다.
    val uiState: StateFlow<MyMusicUiState> = flow { emitAll(getMyMusicOverviewUseCase()) }
        .map { it.toUiState() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), MyMusicUiState())

    private fun MyMusicOverview.toUiState() = MyMusicUiState(
        isLoading = false,
        hasAnyRecord = hasAnyRecord,
        monthListened = monthSummary.listened,
        monthAudioMediaCount = monthSummary.audioMediaCount,
        audioMediaCountByKind = audioMediaCountByKind,
        dayPartFavorites = DayPart.entries.map { dayPart ->
            val favorite = favoriteByDayPart[dayPart]
            DayPartFavoriteUiState(dayPart, favorite?.playlist?.name, favorite?.listened ?: Duration.ZERO)
        },
    )
}
