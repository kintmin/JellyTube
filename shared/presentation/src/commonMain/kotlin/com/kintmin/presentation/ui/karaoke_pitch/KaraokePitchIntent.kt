package com.kintmin.presentation.ui.karaoke_pitch

import com.kintmin.presentation.mvi.ThrottledIntent

sealed interface KaraokePitchIntent {
    data object OnClickAnalyze : KaraokePitchIntent, ThrottledIntent
    data object OnClickCancelAnalysis : KaraokePitchIntent
    data object OnClickPlayPause : KaraokePitchIntent
    data class OnSeek(val positionMs: Long) : KaraokePitchIntent
    data class OnChangeGuideVolume(val volume: Float) : KaraokePitchIntent
    data class OnChangeOriginalVolume(val volume: Float) : KaraokePitchIntent
    data object OnClickNoteEdit : KaraokePitchIntent, ThrottledIntent

    /** 음표 편집에서 돌아오면 저장된 음표를 다시 읽는다. */
    data object OnResume : KaraokePitchIntent
}
