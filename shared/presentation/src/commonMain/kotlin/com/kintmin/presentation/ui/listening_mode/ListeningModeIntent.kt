package com.kintmin.presentation.ui.listening_mode

import com.kintmin.domain.app_setting.model.ListeningModeLayout

sealed interface ListeningModeIntent {
    data object OnRefresh : ListeningModeIntent

    /** 조작부가 아닌 빈 곳을 눌렀다. 조작부를 띄우거나 걷는다. */
    data object OnTapEmptyArea : ListeningModeIntent

    /** 조작부를 만지는 중이다. 사라지기까지의 시간을 처음부터 다시 센다. */
    data object OnInteract : ListeningModeIntent

    data class OnChangeSeek(val seconds: Float) : ListeningModeIntent
    data object OnFinishSeek : ListeningModeIntent

    data class OnSelectTrack(val mediaId: Int) : ListeningModeIntent

    data object OnClickEdit : ListeningModeIntent
    data object OnClickEditDone : ListeningModeIntent
    data class OnTogglePin(val pin: ListeningModePin) : ListeningModeIntent

    /** 화면에 바로 반영한다. 저장은 손을 뗄 때 [OnFinishLayoutChange] 가 한다. */
    data class OnChangeLayout(val layout: ListeningModeLayout) : ListeningModeIntent
    data object OnFinishLayoutChange : ListeningModeIntent
}

enum class ListeningModePin { LYRICS, PLAYBACK_BAR, DISC, CLOCK }
