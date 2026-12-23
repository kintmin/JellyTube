package com.kintmin.domain.chord_studio.rule

import com.kintmin.domain.chord_studio.model.ChordPattern
import com.kintmin.domain.chord_studio.model.ChordPerformance
import com.kintmin.domain.chord_studio.model.ChordSample
import com.kintmin.domain.melody_studio.model.MelodyInstrument
import com.kintmin.domain.melody_studio.model.MelodyNote
import com.kintmin.domain.melody_studio.model.MelodyNote.Companion.TICKS_PER_BEAT
import com.kintmin.domain.melody_studio.model.MelodyNoteLayer
import com.kintmin.domain.melody_studio.model.MelodyScore
import com.kintmin.musictheory.Pitch.Companion.SEMITONES_PER_OCTAVE
import kotlin.math.roundToInt

private const val EIGHTH = TICKS_PER_BEAT / 2
private const val SIXTEENTH = TICKS_PER_BEAT / 4
private const val MIDDLE_C = 60

/** 화음 하나를 치는 한 묶음. */
private class Phrase(val beats: Int, val notes: List<MelodyNote>)

fun performChords(sample: ChordSample, pattern: ChordPattern, instrument: MelodyInstrument): ChordPerformance {
    val chords = sample.chords
    val isSingle = chords.size == 1
    val phrases = chords.map { chord ->
        val midis = chord.map { it.midi }
        when (pattern) {
            ChordPattern.BLOCK -> block(midis)
            ChordPattern.ARPEGGIO -> arpeggio(midis)
            ChordPattern.PULSE -> pulse(midis)
            ChordPattern.WALTZ -> waltz(midis)
            ChordPattern.PHASE -> phase(midis, beats = if (isSingle) 12 else 4)
        }
    }
    // 화음 하나는 한 번만 치면 리듬이 들리지 않는다.
    val isRepeated = isSingle && pattern != ChordPattern.BLOCK && pattern != ChordPattern.PHASE
    val ticksPerChord = phrases.first().beats * TICKS_PER_BEAT
    val notes = (if (isRepeated) phrases + phrases else phrases).flatMapIndexed { index, phrase ->
        phrase.notes.map { it.copy(startTick = it.startTick + index * ticksPerChord) }
    }
    return ChordPerformance(MelodyScore(layers = listOf(MelodyNoteLayer(instrument, notes))), ticksPerChord, chords.size)
}

private fun block(chord: List<Int>) = Phrase(beats = 2, notes = chord.map { MelodyNote(0, 2 * TICKS_PER_BEAT, it) })

private fun arpeggio(chord: List<Int>) = Phrase(
    beats = 2,
    notes = chord.upAndDown(count = 8).mapIndexed { index, midi -> MelodyNote(index * SIXTEENTH, SIXTEENTH, midi) },
)

private fun pulse(chord: List<Int>) = Phrase(
    beats = 2,
    notes = (0 until 4).flatMap { hit ->
        chord.map { MelodyNote(hit * EIGHTH, TICKS_PER_BEAT * 35 / 100, it, velocity = if (hit == 0) 112 else 85) }
    },
)

/** 낮은 음 하나로 첫 박을 딛고 나머지 두 박에 화음을 친다. */
private fun waltz(chord: List<Int>): Phrase {
    val startsLow = chord.first() < MIDDLE_C
    val bass = if (startsLow) chord.first() else chord.first() - SEMITONES_PER_OCTAVE
    val upper = if (startsLow) chord.drop(1) else chord
    return Phrase(
        beats = 3,
        notes = listOf(MelodyNote(0, TICKS_PER_BEAT * 9 / 10, bass, velocity = 112)) + (1..2).flatMap { beat ->
            upper.map { MelodyNote(beat * TICKS_PER_BEAT, TICKS_PER_BEAT * 55 / 100, it, velocity = 84) }
        },
    )
}

private fun phase(chord: List<Int>, beats: Int): Phrase {
    val slowCount = beats * 4
    val fastCount = slowCount * 13 / 12
    val fastStep = beats * TICKS_PER_BEAT / fastCount.toDouble()
    val slow = chord.upAndDown(slowCount)
        .mapIndexed { index, midi -> MelodyNote(index * SIXTEENTH, SIXTEENTH, midi, velocity = 90) }
    val fast = chord.upAndDown(fastCount)
        .mapIndexed { index, midi -> MelodyNote((index * fastStep).roundToInt(), fastStep.toInt(), midi, velocity = 90) }
    return Phrase(beats, slow + fast)
}

/** 아래에서 위로 갔다가 되돌아오기를 [count] 음만큼 되풀이한다. */
private fun List<Int>.upAndDown(count: Int): List<Int> {
    val wave = if (size > 2) this + subList(1, lastIndex).asReversed() else this
    return List(count) { wave[it % wave.size] }
}
