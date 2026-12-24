package com.kintmin.domain.ear_training.model

/** [phrases] 는 앞부분이 같고 끝맺음만 다른 구절이다. */
data class CadenceQuestion(
    val tonality: Tonality,
    val tonicMidi: Int,
    val answer: Cadence,
    val phrases: Map<Cadence, CadencePhrase>,
)

/** [voicings] 는 [chords] 마다 울릴 음을 낮은 음부터 담는다. */
data class CadencePhrase(val chords: List<ProgressionChord>, val voicings: List<List<Int>>) {

    /** 끝맺음을 가르는 마지막 두 화음. */
    val ending: List<ProgressionChord> get() = chords.takeLast(ENDING_LENGTH)
    val endingVoicings: List<List<Int>> get() = voicings.takeLast(ENDING_LENGTH)

    private companion object {
        const val ENDING_LENGTH = 2
    }
}
