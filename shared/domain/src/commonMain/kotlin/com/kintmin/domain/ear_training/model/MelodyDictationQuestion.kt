package com.kintmin.domain.ear_training.model

/**
 * 받아 적을 멜로디. [answer] 는 음이 시작하는 칸마다 으뜸음에서 센 음계의 칸 수이고, 칸은 마디를 이어 0부터 센다.
 * 음은 다음 음이 시작할 때까지 이어져 길이를 따로 묻지 않는다. [isRhythmGiven] 이면 음이 시작하는 칸과 첫 음을 알려 준다.
 */
data class MelodyDictationQuestion(
    val tonality: Tonality,
    val tonicMidi: Int,
    val barCount: Int,
    val answer: Map<Int, Int>,
    val isRhythmGiven: Boolean,
) {
    val cellCount: Int get() = barCount * CELLS_PER_BAR

    /** 답하기 전부터 놓여 있고 바꿀 수 없는 음. */
    val given: Map<Int, Int> get() = if (isRhythmGiven) answer.filterKeys { it == answer.keys.min() } else emptyMap()

    fun canPlaceAt(cell: Int): Boolean = if (isRhythmGiven) cell in answer && cell !in given else cell in 0 until cellCount

    companion object {
        const val BEATS_PER_BAR = 4
        const val CELLS_PER_BEAT = 2
        const val CELLS_PER_BAR = BEATS_PER_BAR * CELLS_PER_BEAT

        /** 낮은 으뜸음부터 높은 으뜸음까지. */
        val STEPS = 0..7
    }
}
