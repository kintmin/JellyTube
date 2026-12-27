package com.kintmin.domain.ear_training.model

/** 최근 [window] 문제 중 [required] 개를 맞히면 기준을 넘는다. 넘지 못해도 [limit] 문제에서 끝난다. */
data class TrainingGoal(val required: Int, val window: Int, val limit: Int)
