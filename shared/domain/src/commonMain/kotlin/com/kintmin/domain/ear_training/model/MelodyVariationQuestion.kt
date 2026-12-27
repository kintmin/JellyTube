package com.kintmin.domain.ear_training.model

/**
 * [motif] 을 [answer] 대로 바꾼 멜로디를 이어 들려준다. [shift], [endingShift], [otherLengths] 는 각각 옮기는 칸 수, 끝 음을
 * 옮기는 칸 수, 바꿀 리듬이다. 답이 아닌 방식으로도 바꿔 들려줄 수 있게 모두 갖는다.
 */
data class MelodyVariationQuestion(
    val doMidi: Int,
    val motif: Motif,
    val shift: Int,
    val endingShift: Int,
    val otherLengths: List<Int>,
    val answer: Set<MelodyVariation>,
)
