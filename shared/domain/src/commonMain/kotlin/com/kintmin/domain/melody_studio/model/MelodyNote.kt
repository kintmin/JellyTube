package com.kintmin.domain.melody_studio.model

/** 위치와 길이를 박 단위로 갖는다. BPM 이 바뀌어도 값은 그대로다. */
data class MelodyNote(
    val startTick: Int,
    val lengthTick: Int,
    val midi: Int,
    val velocity: Int = DEFAULT_VELOCITY,
) {
    val endTick: Int get() = startTick + lengthTick

    companion object {
        /** 4분음표를 16분음표와 셋잇단음표 양쪽으로 나누어떨어지게 하는 값이다. */
        const val TICKS_PER_BEAT = 480
        const val DEFAULT_VELOCITY = 100
        const val MAX_VELOCITY = 127

        /** 피아노 롤에 있는 건반. 벗어난 음은 보이지 않은 채 소리만 난다. */
        val PITCH_RANGE = 24..96
    }
}
