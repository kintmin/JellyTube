package com.kintmin.domain.chord_studio.rule

import com.kintmin.domain.chord_studio.model.ChordPlacement
import com.kintmin.domain.chord_studio.model.ChordRole
import com.kintmin.domain.chord_studio.model.ChordSample
import com.kintmin.domain.chord_studio.model.ChordSection
import com.kintmin.domain.chord_studio.model.EditedNotes
import com.kintmin.domain.melody_studio.model.MelodyNote
import com.kintmin.domain.melody_studio.model.MelodyNoteLayer
import com.kintmin.domain.melody_studio.model.MelodyScore
import com.kintmin.musictheory.Pitch.Companion.SEMITONES_PER_OCTAVE

/** 붙인 뒤에 손으로 고친 음표. [placement] 는 [section] 을 다시 연 자리다. */
internal fun MelodyScore.editsOf(section: ChordSection, placement: ChordPlacement): Map<ChordRole, List<EditedNotes>> {
    val played = voicedProgressionOf(section.song, placement).playedBy(section.song.variation)
    // 2.3.0 이 붙인 것까지 손으로 고친 것으로 보면, 고친 적 없는 긴 화음이 두 번 치는 채로 남는다.
    val playedBefore = voicedProgressionOf(section.song, placement, isBySlot = true).playedBy(section.song.variation)
    return section.parts.filter { it.layerIndex != null }.associate { part ->
        val layer = layers[checkNotNull(part.layerIndex)] as MelodyNoteLayer
        val notes = noteIndicesOf(section, part).map { layer.notes[it] }.map { it.copy(startTick = it.startTick - part.startTick) }
        val expected = listOf(played, playedBefore).map { chords ->
            EditedNotesMover(chords, part.role).replaceIn(chords.notesOf(part.role, section.song.movedTune), part.edits)
                .filter { part.startTick + it.startTick < nextStartAfter(part) }
        }
        part.role to played.editsIn(notes, expected, played.spansOf(part.role), part.edits)
    }
}

/** 화음이 바뀌는 데마다 [notes] 가 앱이 놓았을 [expected] 가운데 어느 것과도 다른 데. 그 뒤로 다시 고치지 않은 [known] 은 그대로 남긴다. */
private fun PlayedChords.editsIn(
    notes: List<MelodyNote>,
    expected: List<List<MelodyNote>>,
    spans: List<ChordSpan>,
    known: List<EditedNotes>,
): List<EditedNotes> {
    val marks = spans.map { it.ticks.first } + known.flatMap { listOf(it.startTick, it.endTick) } + phrase.endTick
    val pieces = marks.filter { it <= phrase.endTick }.distinct().sorted().zipWithNext { start, end -> start until end }
    val changed = pieces.filter { piece -> expected.none { it.startingIn(piece) == notes.startingIn(piece) } }
    val (kept, editedAgain) = known.partition { edit -> changed.none { it.first in edit.ticks } }
    val edits = pieces.filter { piece -> piece in changed || editedAgain.any { piece.first in it.ticks } }.map { piece ->
        val span = spans.last { it.ticks.first <= piece.first }
        val edited = notes.filter { it.startTick in piece }
        EditedNotes(piece.first, piece.last + 1, span.bass, span.chord.tones, variation.dynamics, edited)
    }
    return (kept + edits).sortedBy { it.startTick }
}

/** 다시 연 화음을 [sample] 로 고쳐도 지킬 것. 치는 방식이나 보이싱, 베이스를 바꾼 반주와 새로 고른 가락은 새로 친다. */
internal fun ChordPlacement.editsKeptIn(sample: ChordSample.Varied, played: PlayedChords): Map<ChordRole, List<EditedNotes>> {
    val section = section ?: return emptyMap()
    val before = section.song.variation
    val isPlayedAlike = sample.variation.pattern == before.pattern && sample.variation.voicing == before.voicing
    val kept = edits.mapValues { (role, edits) ->
        val movable = when {
            role == ChordRole.TUNE -> edits.keptIn(sample, section.song, played)
            role == ChordRole.BASS && sample.variation.bassLine != before.bassLine -> emptyList()
            isPlayedAlike -> edits
            else -> emptyList()
        }
        // 흐름이 짧아져 잘려 나갔던 데는 그때의 화음이 돌아와야 되살린다.
        val spans = played.spansOf(role)
        movable.filter { edit -> edit.startTick < section.lengthTick || spans.none { it.meets(edit) && !it.isSameAs(edit) } }
    }
    // 화음 사이에 다른 화음을 끼우는 변주는 뒤 화음을 밀어내, 갈아 끼우지 않은 화음도 그 자리의 것과 달라진다.
    if (sample.variation.change != before.change) return kept
    val accompaniment = kept - ChordRole.TUNE
    val starts = accompaniment.flatMap { (role, edits) ->
        EditedNotesMover(played, role).replaceIn(played.notesOf(role, tune = null), edits).map { it.startTick }
    }
    // 반주를 모두 지운 자리에 고른 화음은 새로 친다. 지운 채로 두면 무엇을 골라도 들리지 않는다.
    val silenced = section.chordsReplacedIn(sample, played)
        .filter { spans -> spans.none { span -> starts.any { it in span.ticks } } }
        .flatten()
    return kept + accompaniment.mapValues { (_, edits) -> edits.filter { edit -> silenced.none { it.meets(edit) } } }
}

/** 그 자리의 것과 다른 화음으로 갈아 끼운 화음마다, 그것이 울리는 동안들. */
private fun ChordSection.chordsReplacedIn(sample: ChordSample.Varied, played: PlayedChords): List<List<ChordSpan>> {
    val old = song.progression.movedTo(sample.progression.tonic).chords
    return played.spans.groupBy { it.chord.source.link }.filter { (index, spans) ->
        val oldIndex = cues.last { it.startTick <= spans.first().ticks.first }.chordIndex
        val new = sample.progression.chords[index]
        !old[oldIndex].isEnharmonicWith(new) || old[oldIndex].bass.pitchClass != new.bass.pitchClass
    }.values.toList()
}

/**
 * 고치기 전의 가락을 새 화음 위에서 불러도 [sample] 의 가락과 같은 데만 남긴다. 으뜸음이 바뀌었으면 가락과 함께 옮기고, 건반을 넘어도
 * 여기서는 그대로 둔다. 그래야 으뜸음을 되돌렸을 때 고친 그대로 돌아온다.
 */
private fun List<EditedNotes>.keptIn(sample: ChordSample.Varied, before: ChordSample.Varied, played: PlayedChords): List<EditedNotes> {
    val tune = sample.movedTune ?: return emptyList()
    val oldTune = sample.copy(tune = before.tune).movedTune ?: return emptyList()
    val lift = oldTune.skeleton.first() - checkNotNull(before.movedTune).skeleton.first()
    val lifted = if (lift == 0) this else map { it.transposedBy(lift) }
    if (tune == oldTune) return lifted
    val (sung, sungBefore) = listOf(tune, oldTune).map { played.sing(it).notes }
    return lifted.filter { sung.startingIn(it.ticks) == sungBefore.startingIn(it.ticks) }
}

private fun EditedNotes.transposedBy(semitones: Int) = copy(
    bass = bass + semitones,
    tones = tones.map { (it + semitones).mod(SEMITONES_PER_OCTAVE) }.toSet(),
    notes = notes.map { it.copy(midi = it.midi + semitones) },
)

private fun List<MelodyNote>.startingIn(ticks: IntRange): Set<MelodyNote> = filter { it.startTick in ticks }.toSet()
