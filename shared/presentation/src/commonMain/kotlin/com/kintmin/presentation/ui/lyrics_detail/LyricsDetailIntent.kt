package com.kintmin.presentation.ui.lyrics_detail

import com.kintmin.presentation.mvi.ThrottledIntent

sealed interface LyricsDetailIntent {
    data object OnClickApply : LyricsDetailIntent, ThrottledIntent
}
