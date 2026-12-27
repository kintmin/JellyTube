package com.kintmin.domain.ear_training.model

import com.kintmin.musictheory.Pitch.Companion.SEMITONES_PER_OCTAVE
import kotlin.math.abs

/**
 * 울리는 음 [midis] 를 낮은 음부터 담는다. 답은 건반의 도에서 센 반음 수(0~11)로 고른다. [doMidi] 는 건반의 도가 내는
 * 높이이고, 상대 음감에서는 실제 도가 아니라 계이름의 도다. [tonality] 는 상대 음감에서만 뜻이 있다.
 */
data class PitchQuestion(val test: PitchTest, val doMidi: Int, val midis: List<Int>, val tonality: Tonality = Tonality.MAJOR) {

    /** 건반의 도이거나 그 바로 아래의 라. */
    val tonicMidi: Int get() = doMidi - tonality.fromTonic(key = 0)

    val answer: Set<Int> = midis.map { (it - doMidi).mod(SEMITONES_PER_OCTAVE) }.toSet()

    /**
     * 건반이 내는 높이. 화음이 다음 도를 넘어가면 울린 음에 가까운 옥타브로 옮긴다. 그대로 두면 정답 바로 옆 건반이 한
     * 옥타브 떨어져 들린다.
     */
    fun midiOf(key: Int): Int {
        val lower = doMidi + key
        val upper = lower + SEMITONES_PER_OCTAVE
        val staysInOctave = midis.last() < doMidi + SEMITONES_PER_OCTAVE
        return if (staysInOctave || distanceTo(lower) <= distanceTo(upper)) lower else upper
    }

    private fun distanceTo(midi: Int): Int = midis.minOf { abs(it - midi) }
}
