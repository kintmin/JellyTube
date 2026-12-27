package com.kintmin.domain.ear_training.model

/** 기준을 넘긴 트레이닝 한 번. 과를 통과했거나, 복습을 한 번 마쳤거나, 그날 헷갈린 짝을 맞힌 것이다. */
data class PassedTraining(val passedAtMillis: Long, val task: TrainingTask)
