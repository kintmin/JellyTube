package com.kintmin.presentation.ui.year_in_listening

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kintmin.domain.extension.todayLocalDate
import com.kintmin.domain.listening_stats.model.YearInListening
import com.kintmin.domain.listening_stats.usecase.GetYearInListeningUseCase
import com.kintmin.presentation.extension.toListenedText
import com.kintmin.presentation.mvi.collectIntents
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

@OptIn(ExperimentalCoroutinesApi::class)
class YearInListeningViewModel constructor(
    private val getYearInListeningUseCase: GetYearInListeningUseCase,
    private val currentYear: Int = todayLocalDate().year,
) : ViewModel() {

    private val _year = MutableStateFlow(currentYear)

    val uiState: StateFlow<YearInListeningUiState> = _year
        .flatMapLatest { year ->
            getYearInListeningUseCase(year)
                .map { it.toUiState() }
                // 해를 넘기는 동안 앞 해의 숫자가 새 해 이름 아래 남지 않게 한다.
                .onStart { emit(YearInListeningUiState(year = year, hasNextYear = year < currentYear)) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), YearInListeningUiState(year = currentYear))

    private val intents = Channel<YearInListeningIntent>(Channel.UNLIMITED)

    init {
        intents.collectIntents(viewModelScope, ::handleIntent)
    }

    fun sendIntent(intent: YearInListeningIntent) { intents.trySend(intent) }

    private fun handleIntent(intent: YearInListeningIntent) {
        when (intent) {
            YearInListeningIntent.OnClickPreviousYear -> _year.update { it - 1 }
            YearInListeningIntent.OnClickNextYear -> _year.update { minOf(it + 1, currentYear) }
        }
    }

    private fun YearInListening.toUiState() = YearInListeningUiState(
        year = year,
        hasNextYear = year < currentYear,
        isLoading = false,
        listened = summary.listened,
        playCount = summary.playCount,
        audioMediaCount = summary.audioMediaCount,
        listenedByMonth = listenedByMonth,
        topAudioMedias = topAudioMedias.map {
            YearTopItemUiState(it.audioMedia.name, "${it.playCount}회", it.audioMedia.displayImageFileFullPath)
        },
        topPlaylists = topPlaylists.map {
            YearTopItemUiState(it.playlist.name, it.listened.toListenedText(), it.playlist.imageFileFullPath)
        },
    )
}
