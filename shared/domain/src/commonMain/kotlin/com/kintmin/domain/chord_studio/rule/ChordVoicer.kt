package com.kintmin.domain.chord_studio.rule

import com.kintmin.domain.chord_studio.model.ChordProgression
import com.kintmin.domain.chord_studio.model.ChordSample
import com.kintmin.musictheory.Chord
import com.kintmin.musictheory.ChordKind
import com.kintmin.musictheory.ChordStack
import com.kintmin.musictheory.Pitch
import com.kintmin.musictheory.PitchLetter
import com.kintmin.musictheory.PitchName
import kotlin.math.abs

private val ALL_KEYS = 36..96

/** 너무 낮아 뭉개지거나 너무 높아 가늘어지지 않는 범위. */
private val COMFORTABLE_KEYS = 43..88

/** 이은 화음에서 근음 위에 얹는 음들의 맨 아래 건반. 여기를 벗어나지 않아야 이을수록 높아지거나 낮아지지 않는다. */
private val UPPER_VOICE_BOTTOMS = 55..69
private const val MAX_UPPER_VOICES = 4

/** 근음을 가온다에서 가장 가까운 자리에 놓는 옥타브의 첫 건반. */
private const val MIDDLE_OCTAVE = 55
private const val BASS_OCTAVE = 48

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

/** 차례로 울릴 화음들. 화음마다 낮은 음부터 담는다. */
val ChordSample.chords: List<List<Pitch>>
    get() = when (this) {
        is ChordSample.Single -> listOf(chord.kind.pitchesFrom(chord.kind.lowestPitch(chord.root)))
        is ChordSample.Connected -> connection.example
        is ChordSample.Linked -> progression.voices.drop(from)
        is ChordSample.Varied -> progression.voices
    }

/** 이미 울린 앞 화음에서 이어 친 자리. */
private val ChordProgression.voices: List<List<Pitch>> get() = voiceChords(allChords).drop(preceding.size)

/**
 * 이은 화음을 칠 자리를 고른다. 3도로 쌓은 화음은 근음을 맨 아래에 두고 나머지를 앞 화음에서 가장 적게
 * 움직인다. 그 밖의 화음은 벌린 모양이 곧 그 화음이라 통째로 옮긴다.
 */
fun voiceChords(chords: List<Chord>): List<List<Pitch>> {
    var previous: List<Pitch>? = null
    return chords.map { chord ->
        if (chord.kind.stack == ChordStack.THIRDS) {
            val upper = upperVoices(chord, previous)
            previous = upper
            listOf(bassUnder(upper.first(), chord.root)) + upper
        } else {
            shape(chord, previous).also { previous = it }
        }
    }
}

private fun upperVoices(chord: Chord, previous: List<Pitch>?): List<Pitch> {
    val upper = if (chord.notes.size > MAX_UPPER_VOICES) chord.notes - chord.root else chord.notes
    val ways = UPPER_VOICE_BOTTOMS
        .filter { key -> upper.any { it.lowestFrom(key).midi == key } }
        .map { key -> upper.map { it.lowestFrom(key) }.sortedBy { it.midi } }
    if (previous == null) return ways.firstOrNull { it.first().name == chord.root } ?: ways.first()
    return ways.minBy { distanceBetween(it, previous) }
}

private fun bassUnder(lowestUpper: Pitch, root: PitchName): Pitch =
    root.lowestFrom(BASS_OCTAVE).takeIf { it.midi < lowestUpper.midi } ?: root.lowestFrom(ALL_KEYS.first)

private fun shape(chord: Chord, previous: List<Pitch>?): List<Pitch> {
    val lowest = chord.kind.lowestPitch(chord.root)
    val ways = listOf(0, -1, 1).map { chord.kind.pitchesFrom(lowest.copy(octave = lowest.octave + it)) }
    val fitting = ways.filter { it.fitsIn(COMFORTABLE_KEYS) }.ifEmpty { ways.filter { it.fitsIn(ALL_KEYS) } }
    return if (previous == null) fitting.first() else fitting.minBy { distanceBetween(it, previous) }
}

private fun ChordKind.lowestPitch(root: PitchName): Pitch =
    root.lowestFrom(MIDDLE_OCTAVE).let { if (this in LOW_KINDS) it.copy(octave = it.octave - 1) else it }

private fun List<Pitch>.fitsIn(keys: IntRange) = first().midi >= keys.first && last().midi <= keys.last

private fun distanceBetween(a: List<Pitch>, b: List<Pitch>): Int = a.sumOf { it.distanceTo(b) } + b.sumOf { it.distanceTo(a) }

private fun Pitch.distanceTo(others: List<Pitch>): Int = others.minOf { abs(it.midi - midi) }
