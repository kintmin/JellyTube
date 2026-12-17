package com.kintmin.presentation.ui.listening_mode

import com.kintmin.domain.listening_mode.model.ListeningModeEffects
import com.kintmin.domain.listening_mode.model.ListeningModeLayout
import com.kintmin.domain.listening_mode.model.ListeningModePin
import com.kintmin.domain.listening_mode.model.ListeningModePlaybackBarStyle

sealed interface ListeningModeIntent {
    data object OnRefresh : ListeningModeIntent

    data object OnShown : ListeningModeIntent
    data object OnHidden : ListeningModeIntent
    data object OnEffectUnavailable : ListeningModeIntent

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
    data class OnSelectPlaybackBarStyle(val style: ListeningModePlaybackBarStyle) : ListeningModeIntent
    data class OnSelectEffects(val effects: ListeningModeEffects) : ListeningModeIntent

    data class OnAddText(val content: String) : ListeningModeIntent
    data class OnEditText(val id: Long, val content: String) : ListeningModeIntent
    data class OnRemoveText(val id: Long) : ListeningModeIntent

    /** 화면에 바로 반영한다. 저장은 손을 뗄 때 [OnFinishLayoutChange] 가 한다. */
    data class OnChangeLayout(val layout: ListeningModeLayout) : ListeningModeIntent
    data object OnFinishLayoutChange : ListeningModeIntent
}
