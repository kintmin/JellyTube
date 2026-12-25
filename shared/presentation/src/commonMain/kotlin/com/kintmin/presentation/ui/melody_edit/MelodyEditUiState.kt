package com.kintmin.presentation.ui.melody_edit

import com.kintmin.domain.audio_edit.model.AudioEditTimeline
import com.kintmin.domain.audio_edit.model.AudioWaveform
import com.kintmin.domain.chord_studio.model.ChordPlacement
import com.kintmin.domain.chord_studio.model.ChordRole
import com.kintmin.domain.chord_studio.model.NoteVariation
import com.kintmin.domain.chord_studio.model.VariedNotes
import com.kintmin.domain.melody_studio.model.MelodyAudioLayer
import com.kintmin.domain.melody_studio.model.MelodyInstrument
import com.kintmin.domain.melody_studio.model.MelodyMaterial
import com.kintmin.domain.melody_studio.model.MelodyNote
import com.kintmin.domain.melody_studio.model.MelodyNoteLayer
import com.kintmin.domain.melody_studio.model.MelodyScore
import com.kintmin.domain.melody_studio.model.MelodySound
import com.kintmin.presentation.extension.label
import com.kintmin.presentation.ui.melody_edit.material.MelodyAudioProblem
import com.kintmin.presentation.ui.melody_edit.material.MelodyMaterialUiState

/** 음표가 붙는 간격. */
enum class MelodyGrid(val label: String, val tick: Int) {
    Quarter("4분", MelodyNote.TICKS_PER_BEAT),
    Eighth("8분", MelodyNote.TICKS_PER_BEAT / 2),
    Sixteenth("16분", MelodyNote.TICKS_PER_BEAT / 4),
}

data class MelodyEditUiState(
    val isLoading: Boolean = true,
    val name: String = "",
    val score: MelodyScore = MelodyScore(),
    /** 음표를 고치는 레이어. null 이면 레이어 목록을 보인다. */
    val openedLayerIndex: Int? = null,
    val selectedNoteIndices: Set<Int> = emptySet(),
    val selectionBox: MelodySelectionBox? = null,
    /** 음표를 통째로 바꿔 들어 보는 동안에만 있다. */
    val varying: VaryingNotes? = null,
    /** 방금 복제하거나 붙인 자리. 화면 밖이면 그리로 옮겨 보인다. */
    val addedTicks: IntRange? = null,
    val grid: MelodyGrid = MelodyGrid.Eighth,
    /** 다음에 찍을 음표의 길이. 마지막으로 만진 음표를 따라간다. */
    val newNoteLengthTick: Int = grid.tick,
    val positionMs: Long = 0,
    val isPlaying: Boolean = false,
    val canUndo: Boolean = false,
    val canRedo: Boolean = false,
    /** 곡으로 저장하는 중. */
    val isSaving: Boolean = false,
    /** 다시 저장할 때 바꿀 원래 곡이 있다. */
    val hasOriginalSong: Boolean = false,
    val hasAudioEdit: Boolean = false,
    val materials: Map<MelodyMaterial, MelodyMaterialUiState> = emptyMap(),
    /** 목록에서 바로 고치는 음원 레이어. */
    val selectedAudioLayerIndex: Int? = null,
    val selectedClipIndex: Int? = null,
    /** 고른 음원을 복사하고 길이를 재는 중. */
    val isAddingAudio: Boolean = false,
    val isSongPickerShown: Boolean = false,
    /** 화음을 고르는 동안에만 있다. */
    val chordPlacement: ChordPlacement? = null,
    /** 붙인 화음을 눌러 [chordPlacement] 를 열었으면 그 화음의 순번이다. */
    val clickedLink: Int? = null,
) {
    val openedLayer: MelodyNoteLayer? get() = openedLayerIndex?.let(score.layers::getOrNull) as? MelodyNoteLayer

    val selectedAudioLayer: MelodyAudioLayer? get() = selectedAudioLayerIndex?.let(score.layers::getOrNull) as? MelodyAudioLayer

    /** 연 레이어의 음표 뒤에 흐리게 깔 레이어. 드럼의 줄은 음높이가 아니라 서로 겹쳐 볼 수 없다. */
    val ghostLayers: List<MelodyNoteLayer>
        get() {
            if (openedLayer?.instrument?.isDrums != false) return emptyList()
            return score.layers
                .filterIndexed { index, layer -> index != openedLayerIndex && !layer.isMuted && layer.volume > 0f }
                .filterIsInstance<MelodyNoteLayer>()
                .filterNot { it.instrument.isDrums }
        }

    /** 끝에 손잡이를 보일 음표. 드럼은 소리의 길이가 정해져 있다. */
    val resizableNoteIndex: Int?
        get() = selectedNoteIndices.singleOrNull()?.takeIf { openedLayer?.instrument?.isDrums == false }

    /** 저장하면 소리가 빠지는 첫 이유. */
    val saveBlocker: MelodyAudioProblem?
        get() = score.layers.filterIsInstance<MelodyAudioLayer>().firstNotNullOfOrNull { layer ->
            problemOf(layer)?.takeIf { it.isSaveBlocked }
        }

    val hasAudioLayer: Boolean get() = score.layers.any { it is MelodyAudioLayer }

    val canSplit: Boolean get() = selectedAudioLayer?.timeline?.canSplit(positionMs) == true
    val canMerge: Boolean get() = selectedAudioLayer?.timeline?.canMerge(positionMs) == true

    fun titleOf(index: Int): String = when (val layer = score.layers[index]) {
        is MelodyNoteLayer -> roleOf(index)?.label ?: layer.instrument.label
        is MelodyAudioLayer -> when {
            problemOf(layer) == MelodyAudioProblem.Disconnected -> "끊긴 음원"
            else -> materials[layer.material]?.title?.ifBlank { null } ?: "음원"
        }
    }

    /** 붙인 화음에서 [index] 번 레이어가 맡은 일. 소리로 부르면 반주를 치는 레이어가 "멜로디" 가 된다. */
    private fun roleOf(index: Int): ChordRole? =
        score.chordSections.flatMap { it.parts }.filter { it.layerIndex == index }.map { it.role }.distinct().singleOrNull()

    private val ChordRole.label: String
        get() = when (this) {
            ChordRole.CHORDS -> "반주"
            ChordRole.BASS -> MelodyInstrument.BASS.label
            ChordRole.TUNE -> MelodyInstrument.LEAD.label
        }

    fun waveformOf(layer: MelodyAudioLayer): AudioWaveform = materials[layer.material]?.waveform ?: AudioWaveform.EMPTY

    /** 파형은 지금 원본의 길이로 읽었으므로 그 길이로 그려야 자리가 맞는다. */
    fun drawnTimelineOf(layer: MelodyAudioLayer): AudioEditTimeline =
        layer.timeline.copy(originDurationMs = materials[layer.material]?.durationMs ?: layer.timeline.originDurationMs)

    fun problemOf(layer: MelodyAudioLayer): MelodyAudioProblem? {
        val material = materials[layer.material] ?: return MelodyAudioProblem.Preparing
        return when (val sound = material.sound) {
            MelodySound.Preparing -> MelodyAudioProblem.Preparing
            MelodySound.Disconnected -> MelodyAudioProblem.Disconnected
            MelodySound.OutOfSpace -> MelodyAudioProblem.OutOfSpace
            is MelodySound.Playable -> when {
                !layer.isMuted && material.durationMs?.let(layer::exceeds) == true -> MelodyAudioProblem.Shortened
                !sound.isComplete -> MelodyAudioProblem.Preparing
                else -> null
            }
        }
    }

    val canAddLayer: Boolean get() = score.layers.size < MelodyScore.MAX_LAYER_COUNT

    /** 음원을 가져오는 중에 저장하면 화면이 닫히며 그 음원이 버려진다. */
    val canSave: Boolean get() = !isLoading && !isSaving && !isAddingAudio && !score.isSilent

    /** 마지막 소리 뒤로 몇 마디를 비워, 이어서 찍을 자리가 늘 있게 한다. */
    val timelineMs: Long
        get() {
            val usedBars = (score.tickAt(score.endMs) + score.ticksPerBar - 1) / score.ticksPerBar
            return score.msOf(maxOf(usedBars + SPARE_BARS, MIN_BARS) * score.ticksPerBar)
        }

    /** [layerIndex] 번 레이어의 [indices] 를 [options] 로 바꿔 [ticks] 동안 들려준다. */
    data class VaryingNotes(
        val layerIndex: Int,
        val indices: Set<Int>,
        val ticks: IntRange,
        val options: Map<NoteVariation, VariedNotes>,
        val sounding: NoteVariation? = null,
    )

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
                    MelodyAudioLayer.initial(MOCK_SONG, durationMs = 3_000),
                    MelodyAudioLayer.initial(MOCK_DISCONNECTED, durationMs = 2_000),
                    MelodyNoteLayer(MelodyInstrument.BASS, listOf(60, 57).mapIndexed { i, midi -> MelodyNote(i * 1_920, 960, midi) }),
                ),
            ),
            materials = mapOf(
                MOCK_SONG to MelodyMaterialUiState(
                    title = "흥얼거린 녹음",
                    durationMs = 3_000,
                    waveform = AudioWaveform(peaks = List(400) { 3_000 + it * 37 % 29_000 }, loadedBucketCount = 400),
                ),
                MOCK_DISCONNECTED to MelodyMaterialUiState(sound = MelodySound.Disconnected),
            ),
            positionMs = 1_200,
        )

        private val MOCK_SONG get() = MelodyMaterial.AppAudio(1)
        private val MOCK_DISCONNECTED get() = MelodyMaterial.AppAudio(2)
    }
}
