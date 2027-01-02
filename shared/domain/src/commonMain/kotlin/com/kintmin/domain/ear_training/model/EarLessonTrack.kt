package com.kintmin.domain.ear_training.model

/** 과가 기르는 귀의 갈래. */
enum class EarLessonTrack {
    INTERVAL,
    CHORD,
    DEGREE,
    HARMONY,
    RHYTHM,
    MELODY,
    ;

    /** 배우는 차례로 놓은 그 갈래의 과. */
    val lessons: List<EarLesson> get() = EarLesson.entries.filter { it.track == this }
}
