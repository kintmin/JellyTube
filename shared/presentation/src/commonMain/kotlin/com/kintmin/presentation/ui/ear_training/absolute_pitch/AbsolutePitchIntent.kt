package com.kintmin.presentation.ui.ear_training.absolute_pitch

sealed interface AbsolutePitchIntent {

    /** 첫 음 듣기, 다음, 결과 보기가 한 버튼이다. */
    data object OnClickProceed : AbsolutePitchIntent
    data object OnClickListen : AbsolutePitchIntent
    data class OnClickKey(val key: Int) : AbsolutePitchIntent
    data object OnClickRestart : AbsolutePitchIntent
    data object OnStop : AbsolutePitchIntent
}
