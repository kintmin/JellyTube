package com.kintmin.presentation.ui.karaoke_pitch

import com.kintmin.presentation.mvi.ThrottledIntent

sealed interface KaraokePitchIntent {
    data object OnClickAnalyze : KaraokePitchIntent, ThrottledIntent
    data object OnClickCancelAnalysis : KaraokePitchIntent
    data object OnClickPlayPause : KaraokePitchIntent
    data class OnSeek(val positionMs: Long) : KaraokePitchIntent
    data class OnChangeGuideVolume(val volume: Float) : KaraokePitchIntent
    data class OnChangeOriginalVolume(val volume: Float) : KaraokePitchIntent
}
