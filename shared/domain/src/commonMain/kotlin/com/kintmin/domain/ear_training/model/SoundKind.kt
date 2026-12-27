package com.kintmin.domain.ear_training.model

/** 듣고 하나를 고르는 소리의 종류. 헷갈린 것은 같은 종류 안에서만 견준다. 이름이 기록에 그대로 저장된다. */
enum class SoundKind {
    INTERVAL,
    CHORD_KIND,
    MAJOR_DEGREE,
    MINOR_DEGREE,
    CADENCE,
    METER,
    MELODY_VARIATION,
}
