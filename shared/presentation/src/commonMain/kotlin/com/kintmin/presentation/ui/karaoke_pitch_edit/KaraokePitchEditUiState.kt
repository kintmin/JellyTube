package com.kintmin.presentation.ui.karaoke_pitch_edit

import com.kintmin.domain.karaoke_pitch.model.PitchNote
import com.kintmin.domain.karaoke_pitch.model.PitchNoteSheet
import com.kintmin.domain.lyrics.model.LyricsLine
import com.kintmin.presentation.ui.karaoke_pitch.KaraokePitchUiState
import com.kintmin.presentation.ui.karaoke_pitch.view.SelectionRect

data class KaraokePitchEditUiState(
    val title: String,
    val durationMs: Long,
    val notes: List<PitchNote>,
    /** 이번 편집에서 전체를 민 누적값. 양수면 뒤로 민 것이다. */
    val shiftedMs: Long,
    val selectedIndices: Set<Int>,
    /** 길게 누른 채 끄는 중인 고르기 사각형. */
    val selectionBox: SelectionRect?,
    /** 손잡이를 끄는 중이면 그 끝, 음높이를 끄는 중이면 null 이고 [isGrabbing] 만 켜진다. */
    val grabbedEdge: PitchNoteSheet.Edge?,
    val isGrabbing: Boolean,
    val lyrics: List<LyricsLine>,
    val hasLyricsFile: Boolean,
    val positionMs: Long,
    val isPlaying: Boolean,
    val guideVolume: Float,
    val originalVolume: Float,
    val canUndo: Boolean,
    val canRedo: Boolean,
    val isDirty: Boolean,
    val isLoading: Boolean,
    val isSaving: Boolean,
) {

    val sheet: PitchNoteSheet get() = PitchNoteSheet(durationMs = durationMs, notes = notes)

    /** 손잡이와 몸통 끌기는 하나만 골랐을 때만 쓴다. 늘이기를 여러 음표에 함께 걸지 않는다. */
    val selectedIndex: Int? get() = selectedIndices.singleOrNull()

    val selectedNote: PitchNote? get() = selectedIndex?.let { notes.getOrNull(it) }

    val canInsertAtPlayhead: Boolean get() = !isLoading && sheet.canInsert(positionMs)

    companion object {

        fun getEmpty(): KaraokePitchEditUiState = KaraokePitchEditUiState(
            title = "",
            durationMs = 0,
            notes = emptyList(),
            shiftedMs = 0,
            selectedIndices = emptySet(),
            selectionBox = null,
            grabbedEdge = null,
            isGrabbing = false,
            lyrics = emptyList(),
            hasLyricsFile = false,
            positionMs = 0,
            isPlaying = false,
            guideVolume = KaraokePitchUiState.DEFAULT_GUIDE_VOLUME,
            originalVolume = 1f,
            canUndo = false,
            canRedo = false,
            isDirty = false,
            isLoading = true,
            isSaving = false,
        )

        fun getMock(): KaraokePitchEditUiState = getEmpty().copy(
            title = "하늘 끝에서 흘린 눈물",
            durationMs = 240_000,
            notes = KaraokePitchUiState.getMock().notes,
            shiftedMs = 30,
            selectedIndices = setOf(2),
            lyrics = KaraokePitchUiState.getMock().lyrics,
            hasLyricsFile = true,
            positionMs = 2_500,
            canUndo = true,
            isDirty = true,
            isLoading = false,
        )
    }
}
