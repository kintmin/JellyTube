package com.kintmin.domain.ear_training.model

/** 한 마디의 리듬. 소리의 길이는 묻지 않고 시작하는 칸만 묻는다. */
data class RhythmQuestion(
    val drums: List<RhythmDrum>,
    val cellsPerBeat: Int,
    val answer: Set<RhythmHit>,
) {
    val cellCount: Int get() = BEATS * cellsPerBeat

    companion object {
        const val BEATS = 4
    }
}
