package com.kintmin.presentation.ui.fullscreen

import com.kintmin.domain.app_setting.model.FullscreenLayout

sealed interface FullscreenIntent {
    data object OnRefresh : FullscreenIntent

    /** 조작부가 아닌 빈 곳을 눌렀다. 조작부를 띄우거나 걷는다. */
    data object OnTapEmptyArea : FullscreenIntent

    /** 조작부를 만지는 중이다. 사라지기까지의 시간을 처음부터 다시 센다. */
    data object OnInteract : FullscreenIntent

    data object OnClickPlayOrPause : FullscreenIntent
    data class OnChangeSeek(val seconds: Float) : FullscreenIntent
    data object OnFinishSeek : FullscreenIntent

    data class OnSelectTrack(val mediaId: Int) : FullscreenIntent

    data object OnClickEdit : FullscreenIntent
    data object OnClickEditDone : FullscreenIntent
    data class OnTogglePin(val pin: FullscreenPin) : FullscreenIntent

    /** 화면에 바로 반영한다. 저장은 손을 뗄 때 [OnFinishLayoutChange] 가 한다. */
    data class OnChangeLayout(val layout: FullscreenLayout) : FullscreenIntent
    data object OnFinishLayoutChange : FullscreenIntent
}

enum class FullscreenPin { LYRICS, PLAYBACK_BAR, DISC }
