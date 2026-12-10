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

    // 탭은 앱이 떠 있는 내내 살아 있다. 볼 때마다 다시 시작해야 자정을 넘긴 뒤에도 "이번 달" 과 "최근" 이 맞다.
    val uiState: StateFlow<MyMusicUiState> = flow { emitAll(getMyMusicOverviewUseCase()) }
        .map { it.toUiState() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), MyMusicUiState())

    private fun MyMusicOverview.toUiState() = MyMusicUiState(
        isLoading = false,
        monthListened = monthSummary.listened,
        monthAudioMediaCount = monthSummary.audioMediaCount,
        audioMediaCountByKind = audioMediaCountByKind,
        dayPartFavorites = DayPart.entries.map { dayPart ->
            val favorite = favoriteByDayPart[dayPart]
            DayPartFavoriteUiState(dayPart, favorite?.playlist?.name, favorite?.listened ?: Duration.ZERO)
        },
    )
}
