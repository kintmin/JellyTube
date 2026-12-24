package com.kintmin.domain.ear_training.model

import com.kintmin.musictheory.Pitch.Companion.SEMITONES_PER_OCTAVE

/** 이어서 울리는 [chords] 는 화음마다 낮은 음부터 담는다. 답은 으뜸음 [doMidi] 에서 센 반음 수(0~11)로 차례대로 고른다. */
data class BassLineQuestion(val doMidi: Int, val chords: List<List<Int>>) {

    val bass: List<Int> = chords.map { it.first() }

    val answer: List<Int> = bass.map { (it - doMidi).mod(SEMITONES_PER_OCTAVE) }
}
