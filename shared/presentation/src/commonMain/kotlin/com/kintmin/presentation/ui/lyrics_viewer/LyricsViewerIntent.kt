package com.kintmin.presentation.ui.lyrics_viewer

import com.kintmin.presentation.mvi.ThrottledIntent

sealed interface LyricsViewerIntent {
    // 재생 위치 폴링 갱신 (싱크 가사 하이라이트용)
    data object OnRefreshPosition : LyricsViewerIntent
    data class OnClickLine(val index: Int) : LyricsViewerIntent
    data object OnClickDeleteLyrics : LyricsViewerIntent, ThrottledIntent
    data object OnClickCreateTranslation : LyricsViewerIntent, ThrottledIntent
    data object OnClickCreateTransliteration : LyricsViewerIntent, ThrottledIntent
}
