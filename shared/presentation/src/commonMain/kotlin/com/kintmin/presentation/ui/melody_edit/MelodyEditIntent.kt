package com.kintmin.presentation.ui.melody_edit

import com.kintmin.domain.melody_studio.model.MelodyInstrument
import com.kintmin.presentation.mvi.ThrottledIntent

sealed interface MelodyEditIntent {
    data object OnClickPlayPause : MelodyEditIntent
    data class OnSeek(val positionMs: Long) : MelodyEditIntent
    data object OnSeekEnded : MelodyEditIntent
    data class OnChangeBpm(val bpm: Int) : MelodyEditIntent

    data class OnAddLayer(val instrument: MelodyInstrument) : MelodyEditIntent, ThrottledIntent
    data class OnDeleteLayer(val index: Int) : MelodyEditIntent, ThrottledIntent
    data class OnOpenLayer(val index: Int) : MelodyEditIntent
    data object OnCloseLayer : MelodyEditIntent

    data class OnSelectGrid(val grid: MelodyGrid) : MelodyEditIntent
    data class OnTapKey(val midi: Int) : MelodyEditIntent
    data class OnTapNote(val index: Int) : MelodyEditIntent
    data class OnTapEmpty(val tick: Int, val midi: Int) : MelodyEditIntent
    data class OnDragNote(val index: Int, val startTick: Int, val midi: Int) : MelodyEditIntent
    data class OnDragNoteEnd(val index: Int, val endTick: Int) : MelodyEditIntent
    data object OnGrabEnded : MelodyEditIntent
    data object OnClickDeleteNote : MelodyEditIntent

    data object OnClickUndo : MelodyEditIntent
    data object OnClickRedo : MelodyEditIntent

    /** 화면이 가려진다. 앱이 이대로 종료될 수 있다. */
    data object OnStop : MelodyEditIntent

    /** [newMediaName] 이 없으면 원래 곡의 소리를 바꾼다. */
    data class OnConfirmSave(val newMediaName: String?) : MelodyEditIntent, ThrottledIntent
}
