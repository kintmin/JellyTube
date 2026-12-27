package com.kintmin.domain.ear_training.model

import com.kintmin.domain.ear_training.model.EarTestLevel.ADVANCED
import com.kintmin.domain.ear_training.model.EarTestLevel.BEGINNER
import com.kintmin.domain.ear_training.model.EarTestLevel.INTERMEDIATE

/** 구절을 끝맺는 방법. [level] 부터 나온다. */
enum class Cadence(val level: EarTestLevel) {
    AUTHENTIC(BEGINNER),
    HALF(BEGINNER),
    DECEPTIVE(INTERMEDIATE),
    PLAGAL(ADVANCED),
}
