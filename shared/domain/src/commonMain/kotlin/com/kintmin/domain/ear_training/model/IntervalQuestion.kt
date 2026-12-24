package com.kintmin.domain.ear_training.model

data class IntervalQuestion(val lowMidi: Int, val answer: EarInterval, val playing: Playing) {

    /** 두 음을 들려주는 방식. */
    enum class Playing {
        UP_AND_DOWN,
        UP_THEN_TOGETHER,
        DOWN_THEN_TOGETHER,
        TOGETHER,
    }
}
