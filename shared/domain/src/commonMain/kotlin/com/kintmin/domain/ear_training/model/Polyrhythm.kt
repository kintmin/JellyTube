package com.kintmin.domain.ear_training.model

/** 같은 시간을 위는 [upper], 아래는 [lower] 로 고르게 나눈 리듬. */
enum class Polyrhythm(val upper: Int, val lower: Int) {
    FOUR_TWO(upper = 4, lower = 2),
    THREE_TWO(upper = 3, lower = 2),
    TWO_THREE(upper = 2, lower = 3),
    FOUR_THREE(upper = 4, lower = 3),
    THREE_FOUR(upper = 3, lower = 4),
    FIVE_THREE(upper = 5, lower = 3),
    FIVE_FOUR(upper = 5, lower = 4),
    ;

    /** 한 바퀴에서 소리가 나는 때를 차례대로 담는다. */
    val onsets: List<Onset>
        get() = (0 until upper * lower).mapNotNull { position ->
            val upperOrder = (position / lower).takeIf { position % lower == 0 }
            val lowerOrder = (position / upper).takeIf { position % upper == 0 }
            if (upperOrder == null && lowerOrder == null) null else Onset(position, upperOrder, lowerOrder)
        }

    /** [position] 은 한 바퀴를 [upper] 와 [lower] 의 곱으로 나눈 자리다. 그때 울리지 않는 쪽의 차례는 null 이다. */
    data class Onset(val position: Int, val upperOrder: Int?, val lowerOrder: Int?)
}
