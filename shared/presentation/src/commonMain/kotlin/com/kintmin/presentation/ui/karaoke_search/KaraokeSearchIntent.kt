package com.kintmin.presentation.ui.karaoke_search

import com.kintmin.presentation.mvi.ThrottledIntent


sealed interface KaraokeSearchIntent {
    data class OnChangeQuery(val query: String) : KaraokeSearchIntent
    data object OnClickSearch : KaraokeSearchIntent
    data class OnClickResult(val item: KaraokeSearchUiState.KaraokeSearchItem) : KaraokeSearchIntent, ThrottledIntent
    data object OnConfirmExternalSearch : KaraokeSearchIntent
    data object OnDismissExternalSearch : KaraokeSearchIntent
}
