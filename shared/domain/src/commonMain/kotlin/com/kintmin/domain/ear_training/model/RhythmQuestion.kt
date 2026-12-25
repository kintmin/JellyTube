package com.kintmin.domain.ear_training.model

/** 한 마디의 리듬. 소리의 길이는 묻지 않고 시작하는 칸만 묻는다. [melody] 는 칸마다 시작하는 음의 높이이고 드럼이면 비어 있다. */
data class RhythmQuestion(
    val test: RhythmTest,
    val lines: List<RhythmLine>,
    val cellsPerBeat: Int,
    val answer: Set<RhythmHit>,
    val melody: Map<Int, Int> = emptyMap(),
) {
    val cellCount: Int get() = BEATS * cellsPerBeat

    companion object {
        const val BEATS = 4
    }
}
