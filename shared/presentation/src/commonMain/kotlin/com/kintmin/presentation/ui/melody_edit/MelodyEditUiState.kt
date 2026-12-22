package com.kintmin.presentation.ui.melody_edit

import com.kintmin.domain.melody_studio.model.MelodyInstrument
import com.kintmin.domain.melody_studio.model.MelodyNote
import com.kintmin.domain.melody_studio.model.MelodyNoteLayer
import com.kintmin.domain.melody_studio.model.MelodyScore

/** 음표가 붙는 간격이자 새 음표의 길이. */
enum class MelodyGrid(val label: String, val tick: Int) {
    Quarter("4분", MelodyNote.TICKS_PER_BEAT),
    Eighth("8분", MelodyNote.TICKS_PER_BEAT / 2),
    Sixteenth("16분", MelodyNote.TICKS_PER_BEAT / 4),
}

data class MelodyEditUiState(
    val isLoading: Boolean = true,
    val name: String = "",
    val score: MelodyScore = MelodyScore(),
    /** null 이면 레이어 목록을 보인다. */
    val openedLayerIndex: Int? = null,
    val selectedNoteIndex: Int? = null,
    val grid: MelodyGrid = MelodyGrid.Eighth,
    val positionMs: Long = 0,
    val isPlaying: Boolean = false,
    val canUndo: Boolean = false,
    val canRedo: Boolean = false,
    /** 곡으로 저장하는 중. */
    val isSaving: Boolean = false,
    /** 다시 저장할 때 바꿀 원래 곡이 있다. */
    val hasOriginalSong: Boolean = false,
    val hasAudioEdit: Boolean = false,
) {
    val openedLayer: MelodyNoteLayer? get() = openedLayerIndex?.let(score.layers::getOrNull) as? MelodyNoteLayer

    val canAddLayer: Boolean get() = score.layers.size < MelodyScore.MAX_LAYER_COUNT

    val canSave: Boolean get() = !isLoading && !isSaving && !score.isSilent

    /** 마지막 소리 뒤로 몇 마디를 비워, 이어서 찍을 자리가 늘 있게 한다. */
    val timelineMs: Long
        get() {
            val usedBars = (score.tickAt(score.endMs) + MelodyScore.TICKS_PER_BAR - 1) / MelodyScore.TICKS_PER_BAR
            return score.msOf(maxOf(usedBars + SPARE_BARS, MIN_BARS) * MelodyScore.TICKS_PER_BAR)
        }

    companion object {
        private const val SPARE_BARS = 4
        private const val MIN_BARS = 8

        fun getMock() = MelodyEditUiState(
            isLoading = false,
            name = "새 멜로디 1",
            score = MelodyScore(
                layers = listOf(
                    MelodyNoteLayer(
                        MelodyInstrument.LEAD,
                        listOf(64, 67, 69, 67, 64, 62, 60).mapIndexed { i, midi -> MelodyNote(i * 480, 480, midi) },
                    ),
                    MelodyNoteLayer(
                        MelodyInstrument.DRUMS,
                        (0 until 8).map { MelodyNote(it * 480, 240, if (it % 2 == 0) 36 else 38) },
                    ),
                ),
            ),
            positionMs = 1_200,
        )
    }
}
