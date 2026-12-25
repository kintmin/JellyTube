package com.kintmin.domain.ear_training.model

/**
 * 화음 위의 멜로디 음 [melody] 를 묻는다. 도에서 센 반음 수(0~11)다. [chords] 가 둘이면 그 음이 든 화음을, 하나면 그 화음에서
 * 맡은 자리를 고른다.
 */
data class MelodyChordQuestion(
    val doMidi: Int,
    val melody: Int,
    val chords: List<ProgressionChord>,
    val answer: MelodyChordAnswer,
) {
    val asksRole: Boolean get() = chords.size == 1
}
