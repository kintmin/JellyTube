package com.kintmin.domain.chord_studio.rule

import com.kintmin.domain.chord_studio.model.ChordPlacement
import com.kintmin.domain.chord_studio.model.ChordSample
import com.kintmin.musictheory.Chord
import com.kintmin.musictheory.ChordKind
import com.kintmin.musictheory.Pitch
import com.kintmin.musictheory.Pitch.Companion.SEMITONES_PER_OCTAVE

/** 근음을 가온다에서 가장 가까운 자리에 놓는 옥타브의 첫 건반. */
private const val MIDDLE_OCTAVE = 55

/** 넓게 벌리거나 묵직해야 하는 화음. 한 옥타브 낮게 친다. */
private val LOW_KINDS = setOf(
    ChordKind.DOMINANT_7_FLAT_9,
    ChordKind.DOMINANT_7_SHARP_9,
    ChordKind.DOMINANT_9_SHARP_11,
    ChordKind.DOMINANT_13,
    ChordKind.DOMINANT_7_FLAT_13,
    ChordKind.QUINTAL,
    ChordKind.POWER,
    ChordKind.TRITONE_POWER,
    ChordKind.SPREAD_CLUSTER,
    ChordKind.POLYCHORD,
    ChordKind.ELEKTRA,
    ChordKind.AUGURS,
    ChordKind.MYSTIC,
    ChordKind.FARBEN,
    ChordKind.OVERTONE,
)

/** 화음 하나만 들어 볼 때의 건반. 종류끼리 견줄 수 있게 정해진 모양 그대로 놓는다. */
internal val Chord.shapeKeys: List<Int>
    get() {
        val lowest = root.pitchClass.inOctaveFrom(if (kind in LOW_KINDS) MIDDLE_OCTAVE - SEMITONES_PER_OCTAVE else MIDDLE_OCTAVE)
        return kind.voicing.map { lowest + it.semitones }
    }

/** [keys] 안에 이 종류의 모양이 그대로 들어 있는가. */
internal fun ChordKind.hasShapeIn(keys: List<Int>): Boolean = keys.any { key -> voicing.all { key + it.semitones in keys } }

/** 차례로 울릴 화음들의 음. 화음마다 낮은 음부터 담는다. [placement] 에 붙일 것이면 거기서 울릴 자리로 준다. */
fun ChordSample.Plain.pitchesIn(placement: ChordPlacement?): List<List<Pitch>> {
    val names = when (this) {
        is ChordSample.Single -> listOf(chord.notes)
        is ChordSample.Connected -> connection.example.map { chord -> chord.map { it.name } }
        is ChordSample.Linked -> progression.chords.map { it.notes }
    }
    val from = (this as? ChordSample.Linked)?.from ?: 0
    return voicedProgressionOf(this, placement).chords.distinctBy { it.source.link }.drop(from).map { chord ->
        val notes = names[chord.source.link]
        chord.keys.all.map { key -> notes.first { it.pitchClass == key % SEMITONES_PER_OCTAVE }.lowestFrom(key) }
    }
}
