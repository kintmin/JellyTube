package com.kintmin.presentation.ui.year_in_listening

sealed interface YearInListeningIntent {
    data object OnClickPreviousYear : YearInListeningIntent
    data object OnClickNextYear : YearInListeningIntent
}
