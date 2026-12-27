package com.kintmin.domain.ear_training.model

/** 이어서 울리는 [chords] 는 화음마다 낮은 음부터 담는다. 답은 계이름을 차례대로 고르고, 도에서 센 반음 수(0~11)다. */
data class BassLineQuestion(val tonality: Tonality, val tonicMidi: Int, val chords: List<List<Int>>) {

    val bass: List<Int> = chords.map { it.first() }

    val answer: List<Int> = bass.map { tonality.keyOf(it - tonicMidi) }
}
