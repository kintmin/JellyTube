package com.kintmin.domain.chord_studio.rule

import com.kintmin.musictheory.Pitch.Companion.SEMITONES_PER_OCTAVE
import com.kintmin.musictheory.Scale

/** 으뜸음에서 반음 0..11 만큼 떨어진 음이 일곱 음 음계의 몇째 음인가. 올린 4도이자 내린 5도인 음은 5도로 본다. */
private val DEGREES = listOf(0, 1, 1, 2, 2, 3, 4, 4, 5, 5, 6, 6)

/** 모든 음을 [scale] 로 옮긴다. 옮긴 뒤에도 그 음계의 특징음이 한 번도 나오지 않으면 이웃한 음계와 똑같이 들리므로, 화음 하나에 넣는다. */
internal fun VoicedProgression.movedInto(scale: Scale): List<ChordVoices> {
    val moved = chords.map { chord ->
        val keys = chord.keys.all.map { it.movedInto(scale, tonic) }.keptApart(scale, tonic)
        val tones = chord.tones.map { it.movedInto(scale, tonic) }.keptApart(scale, tonic).map { it.mod(SEMITONES_PER_OCTAVE) }
        val root = chord.root.movedInto(scale, tonic).mod(SEMITONES_PER_OCTAVE)
        chord.changedTo(VoicedKeys(keys.first(), keys.drop(1).thinTo(7)), tones = tones.toSet(), root = root)
    }
    val characteristic = scale.characteristic?.let { (tonic + it.semitones) % SEMITONES_PER_OCTAVE }
    if (characteristic == null || moved.any { characteristic in it.pitchClasses }) return moved
    val host = moved.minBy { it.frictionWith(characteristic) }
    return moved.map { chord ->
        if (chord !== host) return@map chord
        chord.changedTo(chord.keys.inserting(characteristic), tones = chord.tones + characteristic, root = chord.root)
    }
}

/** 일곱 음 음계로는 몇째 음인지를 지켜 옮겨야 화음의 짜임이 남는다. 그 밖의 음계로는 가장 가까운 음으로 옮긴다. */
private fun Int.movedInto(scale: Scale, tonic: Int): Int {
    val fromTonic = (this - tonic).mod(SEMITONES_PER_OCTAVE)
    return when {
        fromTonic in scale.pitchClasses -> this
        scale.degrees.size == 7 -> this + scale.degrees[DEGREES[fromTonic]].semitones - fromTonic
        (fromTonic - 1) in scale.pitchClasses -> this - 1
        else -> this + 1
    }
}

/** 반음으로 붙은 음들이 음이 적은 음계에서 모두 한 음으로 뭉치면 화음이 아니게 되므로, 그 음계에서 한 걸음씩 벌린다. */
private fun List<Int>.keptApart(scale: Scale, tonic: Int): List<Int> {
    if (any { !it.isSameNoteAs(first()) }) return this
    return mapIndexed { step, key ->
        generateSequence(key) { it + 1 }.filter { (it - tonic).mod(SEMITONES_PER_OCTAVE) in scale.pitchClasses }.elementAt(step)
    }
}

/** [note] 를 얹으면 거슬리는 정도. 반음으로 부딪치는 음이 적을수록 낫고, 비어 있던 3도나 6도를 채우면 더 낫다. */
private fun ChordVoices.frictionWith(note: Int): Int {
    val clashes = pitchClasses.count { (it - note).mod(SEMITONES_PER_OCTAVE) in listOf(1, 11) }
    val interval = (note - root).mod(SEMITONES_PER_OCTAVE)
    val comfort = when {
        interval in 3..4 && intervals.none { it in 3..4 } -> 2
        interval in 8..9 -> 1
        else -> 0
    }
    return clashes * 4 - comfort
}
