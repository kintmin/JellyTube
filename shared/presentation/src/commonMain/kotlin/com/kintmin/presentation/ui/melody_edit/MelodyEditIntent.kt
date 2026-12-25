package com.kintmin.presentation.ui.melody_edit

import com.kintmin.domain.audio_edit.model.AudioEditTimeline
import com.kintmin.domain.chord_studio.model.ChordPerformance
import com.kintmin.domain.chord_studio.model.NoteVariation
import com.kintmin.domain.melody_studio.model.MelodyInstrument
import com.kintmin.presentation.mvi.ThrottledIntent

sealed interface MelodyEditIntent {
    data object OnClickPlayPause : MelodyEditIntent
    data class OnSeek(val positionMs: Long) : MelodyEditIntent
    data object OnSeekEnded : MelodyEditIntent
    data class OnChangeTempo(val bpm: Int, val beatsPerBar: Int) : MelodyEditIntent

    data class OnAddLayer(val instrument: MelodyInstrument) : MelodyEditIntent, ThrottledIntent
    /** 앱의 곡을 고른다. [replacedLayerIndex] 가 있으면 그 레이어의 끊긴 음원을 잇는다. */
    data class OnClickAppSong(val replacedLayerIndex: Int? = null) : MelodyEditIntent
    data class OnClickAudioFile(val replacedLayerIndex: Int? = null) : MelodyEditIntent, ThrottledIntent
    data class OnSelectSong(val audioMediaId: Int) : MelodyEditIntent, ThrottledIntent
    data object OnDismissSongPicker : MelodyEditIntent
    data class OnPickAudioFiles(val contentUris: List<String>) : MelodyEditIntent
    data class OnToggleMute(val index: Int) : MelodyEditIntent
    data class OnChangeVolume(val index: Int, val volume: Float) : MelodyEditIntent
    data class OnDeleteLayer(val index: Int) : MelodyEditIntent, ThrottledIntent
    /** 음표 레이어면 음표를 찍는 화면을 열고, 음원 레이어면 목록에서 고른다. */
    data class OnOpenLayer(val index: Int) : MelodyEditIntent
    data object OnCloseLayer : MelodyEditIntent

    data class OnSelectGrid(val grid: MelodyGrid) : MelodyEditIntent
    /** 건반을 눌렀거나, 누른 채 다른 건반으로 옮겨 갔다. */
    data class OnPressKey(val midi: Int) : MelodyEditIntent
    data object OnReleaseKey : MelodyEditIntent

    /** 음표에 손가락이 닿았다. 누르기인지 끌기인지는 아직 모른다. */
    data class OnPressNote(val index: Int) : MelodyEditIntent

    data object OnReleaseNote : MelodyEditIntent
    data class OnTapNote(val index: Int) : MelodyEditIntent
    data class OnTapEmpty(val tick: Int, val midi: Int) : MelodyEditIntent
    /** 잡은 자리에서 손가락이 옆으로 [deltaTick], 아래로 [deltaRow] 줄 움직였다. 고른 음표를 잡았으면 고른 것이 모두 움직인다. */
    data class OnDragNote(val index: Int, val deltaTick: Int, val deltaRow: Int) : MelodyEditIntent
    data class OnDragNoteEnd(val index: Int, val deltaTick: Int) : MelodyEditIntent
    data object OnGrabEnded : MelodyEditIntent
    data class OnDragSelectionBox(val box: MelodySelectionBox) : MelodyEditIntent
    data object OnSelectionBoxEnded : MelodyEditIntent
    data object OnClickDeleteNotes : MelodyEditIntent
    data object OnClickDuplicateNotes : MelodyEditIntent

    /** 고른 음표를 통째로 바꿔 들어 보러 간다. */
    data object OnClickVaryNotes : MelodyEditIntent

    /** 레이어의 음표를 모두 바꿔 들어 보러 간다. */
    data class OnClickVaryLayer(val index: Int) : MelodyEditIntent

    /** 바꾸면 어떤 소리가 되는지 들려준다. 울리고 있는 것이면 멈춘다. */
    data class OnClickVariation(val variation: NoteVariation) : MelodyEditIntent
    data class OnChooseVariation(val variation: NoteVariation) : MelodyEditIntent
    data object OnDismissVariations : MelodyEditIntent

    /** 복제하거나 붙인 것이 보이게 화면을 옮겼다. 비워야 같은 자리에 다시 복제해도 또 옮긴다. */
    data object OnAddedNotesShown : MelodyEditIntent

    /** 재생선이 있는 마디에 붙일 화음을 고른다. */
    data object OnClickAddChords : MelodyEditIntent

    /** 곡에 붙인 [sectionIndex] 번째 흐름의 [link] 번째 화음을 바꾸러 간다. */
    data class OnClickChord(val sectionIndex: Int, val link: Int) : MelodyEditIntent
    data class OnPasteChords(val chords: ChordPerformance) : MelodyEditIntent
    data object OnDismissChords : MelodyEditIntent

    data class OnSelectClip(val layerIndex: Int, val index: Int) : MelodyEditIntent
    data class OnGrabClip(val layerIndex: Int, val index: Int) : MelodyEditIntent

    /** 끌던 조각을 잡기 전으로 되돌린다. */
    data object OnCancelClipGrab : MelodyEditIntent
    data object OnClearAudioSelection : MelodyEditIntent
    data class OnDragClipEdge(val layerIndex: Int, val index: Int, val edge: AudioEditTimeline.Edge, val ms: Long) : MelodyEditIntent
    data class OnDragClip(val layerIndex: Int, val index: Int, val positionMs: Long) : MelodyEditIntent

    /** 듣는 자리에서 자르거나, 맞닿은 두 조각 사이면 병합한다. */
    data object OnClickSplitOrMerge : MelodyEditIntent
    data object OnClickDeleteClip : MelodyEditIntent, ThrottledIntent

    /** 짧아진 원본에 배치를 맞춘다. */
    data object OnClickFitToSource : MelodyEditIntent

    data object OnClickUndo : MelodyEditIntent
    data object OnClickRedo : MelodyEditIntent

    /** 화면이 가려진다. 앱이 이대로 종료될 수 있다. */
    data object OnStop : MelodyEditIntent

    /** 온전히 들리지 않는 음원이 있는데 저장을 눌렀다. */
    data object OnClickBlockedSave : MelodyEditIntent, ThrottledIntent

    /** [newMediaName] 이 없으면 원래 곡의 소리를 바꾼다. */
    data class OnConfirmSave(val newMediaName: String?) : MelodyEditIntent, ThrottledIntent
}
