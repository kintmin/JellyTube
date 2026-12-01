package com.kintmin.presentation.ui.lyrics_edit

import com.kintmin.presentation.mvi.ThrottledIntent


sealed interface LyricsEditIntent {
    data class OnChangeTime(val rowId: Int, val timeMs: Long) : LyricsEditIntent
    data class OnChangeText(val rowId: Int, val text: String) : LyricsEditIntent
    data class OnChangeTranslation(val rowId: Int, val text: String) : LyricsEditIntent
    data class OnChangeTransliteration(val rowId: Int, val text: String) : LyricsEditIntent
    data class OnAddRowBelow(val rowId: Int) : LyricsEditIntent, ThrottledIntent
    data class OnDeleteRow(val rowId: Int) : LyricsEditIntent
    data object OnUndoDeleteRow : LyricsEditIntent
    data object OnSplitByNewline : LyricsEditIntent
    data object OnClickSave : LyricsEditIntent, ThrottledIntent
}
