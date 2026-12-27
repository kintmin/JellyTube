package com.kintmin.presentation.ui.audio_media_detail

import com.kintmin.presentation.mvi.ThrottledIntent

sealed interface AudioMediaDetailIntent {
    data object OnClickDeleteAudioMedia : AudioMediaDetailIntent, ThrottledIntent
    data object OnClickUnlinkKaraokeNumber : AudioMediaDetailIntent, ThrottledIntent
    data class OnSubmitKaraokeNumber(val number: String) : AudioMediaDetailIntent, ThrottledIntent
    data object OnClickRevertAudioEdit : AudioMediaDetailIntent, ThrottledIntent
    data object OnClickMoveToDevice : AudioMediaDetailIntent, ThrottledIntent
    data object OnClickShare : AudioMediaDetailIntent, ThrottledIntent
}
