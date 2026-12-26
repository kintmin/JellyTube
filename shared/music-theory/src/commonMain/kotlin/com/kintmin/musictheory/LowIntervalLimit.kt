package com.kintmin.musictheory

/**
 * 음정의 반음 수마다, 아래 음이 이 건반보다 낮으면 두 음이 뭉개진다. 책마다 조금씩 다르고 이것은 Robin Hoffmann 의 표
 * (robin-hoffmann.com/dfsb/low-interval-limits)다. 여기 없는 음정은 낮은 데서도 뭉개지지 않는다.
 */
private val LOWEST_CLEAR_KEYS = mapOf(
    1 to 52, 2 to 51, 3 to 48, 4 to 46, 5 to 46, 6 to 46, 7 to 34, 8 to 43, 9 to 41, 10 to 41, 11 to 41,
    13 to 40, 14 to 39, 15 to 36, 16 to 34,
)

/** 건반 번호가 [low] 인 음 위에 [high] 를 함께 울리면 뭉개지는가. */
fun isMuddy(low: Int, high: Int): Boolean = low < (LOWEST_CLEAR_KEYS[high - low] ?: 0)
