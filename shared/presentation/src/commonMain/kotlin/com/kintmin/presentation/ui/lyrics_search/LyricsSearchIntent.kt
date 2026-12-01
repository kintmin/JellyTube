package com.kintmin.presentation.ui.lyrics_search

import com.kintmin.presentation.mvi.ThrottledIntent


sealed interface LyricsSearchIntent {
    data class OnChangeQuery(val query: String) : LyricsSearchIntent
    data object OnClickSearch : LyricsSearchIntent
    data class OnClickResult(val item: LyricsSearchUiState.LyricsSearchItem) : LyricsSearchIntent, ThrottledIntent
    data object OnClickAddLyricsManually : LyricsSearchIntent, ThrottledIntent
    data object OnConfirmExternalSearch : LyricsSearchIntent
    data object OnDismissExternalSearch : LyricsSearchIntent
}
