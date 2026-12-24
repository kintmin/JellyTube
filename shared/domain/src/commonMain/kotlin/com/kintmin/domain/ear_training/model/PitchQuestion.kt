package com.kintmin.domain.ear_training.model

import com.kintmin.musictheory.Pitch.Companion.SEMITONES_PER_OCTAVE

/**
 * 울리는 음 [midis] 를 낮은 음부터 담는다. 답은 건반의 도에서 센 반음 수(0~11)로 고른다. [doMidi] 는 건반의 도가 내는
 * 높이이고, 상대 음감에서는 실제 도가 아니라 으뜸음이다.
 */
data class PitchQuestion(val test: PitchTest, val doMidi: Int, val midis: List<Int>) {

    val answer: Set<Int> = midis.map { (it - doMidi).mod(SEMITONES_PER_OCTAVE) }.toSet()

    /** 정답인 건반은 문제에서 울린 바로 그 높이를 내야 들은 것과 견줄 수 있다. */
    fun midiOf(key: Int): Int =
        midis.firstOrNull { (it - doMidi).mod(SEMITONES_PER_OCTAVE) == key } ?: (doMidi + key)
}
