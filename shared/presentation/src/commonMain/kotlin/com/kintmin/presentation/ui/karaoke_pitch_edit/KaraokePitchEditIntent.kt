package com.kintmin.presentation.ui.karaoke_pitch_edit

import com.kintmin.domain.karaoke_pitch.model.PitchNoteSheet
import com.kintmin.presentation.mvi.ThrottledIntent
import com.kintmin.presentation.ui.karaoke_pitch.view.SelectionRect

sealed interface KaraokePitchEditIntent {
    data object OnClickPlayPause : KaraokePitchEditIntent
    data class OnSeek(val positionMs: Long) : KaraokePitchEditIntent
    data class OnChangeGuideVolume(val volume: Float) : KaraokePitchEditIntent
    data class OnChangeOriginalVolume(val volume: Float) : KaraokePitchEditIntent

    data class OnTapNote(val index: Int) : KaraokePitchEditIntent
    data class OnTapEmpty(val positionMs: Long) : KaraokePitchEditIntent
    data class OnLongPressEmpty(val positionMs: Long, val midi: Int) : KaraokePitchEditIntent
    data class OnDragSelectionBox(val box: SelectionRect) : KaraokePitchEditIntent
    data object OnSelectionBoxEnded : KaraokePitchEditIntent
    data class OnGrabStarted(val edge: PitchNoteSheet.Edge?) : KaraokePitchEditIntent
    data class OnDragEdge(val index: Int, val edge: PitchNoteSheet.Edge, val positionMs: Long) : KaraokePitchEditIntent
    data class OnDragPitch(val index: Int, val midi: Int) : KaraokePitchEditIntent
    data object OnGrabEnded : KaraokePitchEditIntent

    data class OnClickStepPitch(val semitones: Int) : KaraokePitchEditIntent
    data object OnClickDelete : KaraokePitchEditIntent
    data object OnClickInsert : KaraokePitchEditIntent
    data class OnClickShift(val deltaMs: Long) : KaraokePitchEditIntent

    data object OnClickUndo : KaraokePitchEditIntent
    data object OnClickRedo : KaraokePitchEditIntent
    data object OnClickSave : KaraokePitchEditIntent, ThrottledIntent
}
