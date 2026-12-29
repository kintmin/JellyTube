package com.kintmin.domain.chord_studio.rule

import com.kintmin.domain.chord_studio.model.ChordPattern
import com.kintmin.domain.chord_studio.model.ChordPlacement
import com.kintmin.domain.chord_studio.model.ChordRole
import com.kintmin.domain.chord_studio.model.ChordSample
import com.kintmin.domain.chord_studio.model.ChordSection
import com.kintmin.domain.chord_studio.model.ChordVariation
import com.kintmin.domain.chord_studio.model.ChordVoicing
import com.kintmin.domain.chord_studio.model.PlacedChords
import com.kintmin.domain.melody_studio.model.MelodyInstrument
import com.kintmin.domain.melody_studio.model.MelodyNote
import com.kintmin.domain.melody_studio.model.MelodyNoteLayer
import com.kintmin.domain.melody_studio.model.MelodyScore
import kotlin.random.Random

/** 우연에 맡기는 방식도 다시 칠 때 같은 음을 뽑게 한다. */
private const val SEED = 7

/** 화음의 음을 빠뜨리지도 더하지도 않는 방식. */
internal val FAITHFUL_PATTERNS =
    listOf(ChordPattern.BLOCK, ChordPattern.UP_AND_DOWN, ChordPattern.PULSE, ChordPattern.WALTZ, ChordPattern.PHASE)

/** 첫 마디에만 음이 있는 멜로디. */
internal val FIRST_BAR_MELODY =
    MelodyNoteLayer(MelodyInstrument.LEAD, listOf(MelodyNote(startTick = 0, lengthTick = BAR, midi = 72)))

internal fun sampleOf(pattern: ChordPattern, voicing: ChordVoicing = ChordVoicing.CLOSE) =
    ChordSample.Varied(POSSIBLE_PROGRESSIONS[1].uneven, ChordVariation(pattern = pattern, voicing = voicing))

/** 첫 마디의 멜로디 뒤에 화음을 두 번 이어 붙인 곡. */
internal fun pasted(sample: ChordSample.Varied, hasTune: Boolean, song: MelodyScore = MelodyScore()): MelodyScore =
    (1..2).fold(song.copy(layers = listOf(FIRST_BAR_MELODY)) to song.ticksPerBar * 2) { (score, tick), _ ->
        val placement = chordPlacementAt(score, score.msOf(tick), openedLayerIndex = null)
        val linked = sample.copy(progression = sample.progression.after(placement.preceding))
        val tune = if (hasTune) recommendTunes(linked, placement, feeling = null, count = 1).first() else null
        val chords = performChords(linked.copy(tune = tune), ChordPattern.BLOCK, MelodyInstrument.SOFT_LEAD, Random(SEED), placement)
        placement.place(chords).let { it.performance.score to it.endTick }
    }.first

internal fun MelodyScore.placementAt(tick: Int): ChordPlacement = chordPlacementAt(this, msOf(tick), openedLayerIndex = null)

internal fun paste(sample: ChordSample.Varied, song: MelodyScore = MelodyScore(), tick: Int = 0): PlacedChords {
    val placement = song.placementAt(tick)
    return placement.place(performChords(sample, ChordPattern.BLOCK, MelodyInstrument.SOFT_LEAD, placement = placement))
}

/** [section] 을 다시 열어 [change] 한 것을 놓은 곡. */
internal fun MelodyScore.redoing(
    section: ChordSection,
    random: Random = Random(SEED),
    change: (ChordSample.Varied) -> ChordSample.Varied = { it },
): MelodyScore {
    val placement = reopening(section)
    val instrument = placement.instrument ?: MelodyInstrument.LEAD
    return placement.place(performChords(change(section.song), ChordPattern.BLOCK, instrument, random, placement)).performance.score
}

internal fun MelodyScore.notesOf(section: ChordSection, role: ChordRole): List<MelodyNote> {
    val part = section.parts.first { it.role == role }
    val layer = layers[checkNotNull(part.layerIndex)] as MelodyNoteLayer
    return noteIndicesOf(section, part).map(layer.notes::get).sorted()
}

internal fun List<MelodyNote>.sorted() = sortedWith(compareBy({ it.startTick }, { it.midi }, { it.lengthTick }))

/** 다시 놓은 음표와 흐름은 뒤에 적히므로 적힌 차례는 견주지 않는다. 무엇을 손으로 고쳤는지는 다시 놓을 때 적히므로 그것도 뺀다. */
internal val MelodyScore.inOrder: MelodyScore
    get() = copy(
        layers = layers.map { (it as MelodyNoteLayer).copy(notes = it.notes.sorted()) },
        chordSections = chordSections.sortedBy { it.startTick }
            .map { section -> section.copy(parts = section.parts.map { it.copy(edits = emptyList()) }) },
    )

/** [section] 의 [role] 에 드는 음표를 [change] 한 곡. 그 부분에서 몇 번째 음표인지 함께 주고, null 로 바꾼 음표는 지운다. */
internal fun MelodyScore.editing(section: ChordSection, role: ChordRole, change: (Int, MelodyNote) -> MelodyNote?): MelodyScore {
    val part = section.parts.first { it.role == role }
    val indices = noteIndicesOf(section, part)
    val edited = layers.mapIndexed { layerIndex, layer ->
        if (layerIndex != part.layerIndex) return@mapIndexed layer
        val notes = (layer as MelodyNoteLayer).notes
        layer.copy(notes = notes.mapIndexedNotNull { at, note -> if (at in indices) change(indices.indexOf(at), note) else note })
    }
    return copy(layers = edited).trackingChordsFrom(this)
}

/** [section] 의 부분마다 그 음표를 [change] 한 곡들. */
internal fun MelodyScore.editingEachPart(section: ChordSection, change: (MelodyNote) -> MelodyNote?): List<MelodyScore> =
    section.parts.map { part -> editing(section, part.role) { _, note -> change(note) } }
