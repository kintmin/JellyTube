package com.kintmin.domain.ear_training.model

/** 한 종류의 소리를 듣고 답한 것의 통계. [sounds] 는 들은 소리만 그 종류가 놓이는 차례로, [weeks] 는 오래된 주부터 담는다. */
data class EarStatistics(
    val kind: SoundKind,
    val sounds: List<SoundStatistics>,
    val weeks: List<WeeklyAnswers>,
)
