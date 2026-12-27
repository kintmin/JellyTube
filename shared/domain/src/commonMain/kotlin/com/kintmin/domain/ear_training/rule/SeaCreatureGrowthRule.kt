package com.kintmin.domain.ear_training.rule

import com.kintmin.domain.ear_training.model.AnsweredSession
import com.kintmin.domain.ear_training.model.EarLesson
import com.kintmin.domain.ear_training.model.EarTrainingMode

/** 아케이드에서 하나를 맞히면 바다 생물이 자라는 길이. */
private const val ARCADE_HIT_MILLIMETERS = 1

/**
 * 트레이닝에서 [lesson] 의 문제 하나를 맞히면 바다 생물이 자라는 길이. 과가 없는 직접 만든 연습은 쉬운 소리만 남길 수 있어 가장 낮은
 * 단계만큼 자란다.
 */
private fun trainingHitMillimeters(lesson: EarLesson?): Int = 2 * (lesson?.stage ?: 1) + 1

/** 이 판에서 맞힌 것이 바다 생물을 키운 길이. */
val AnsweredSession.growthMillimeters: Int
    get() = when (mode) {
        EarTrainingMode.ARCADE_MIX, EarTrainingMode.ARCADE_GAME -> correctCount * ARCADE_HIT_MILLIMETERS
        EarTrainingMode.LESSON,
        EarTrainingMode.REVIEW,
        EarTrainingMode.CONFUSED_PAIR,
        EarTrainingMode.CHOICE_EXAM,
        EarTrainingMode.CUSTOM_PRACTICE,
        -> correctCount * trainingHitMillimeters(lesson)
    }

val ArcadeRun.growthMillimeters: Int get() = hitCount * ARCADE_HIT_MILLIMETERS

val TrainingRun.growthMillimeters: Int get() = results.count { it } * trainingHitMillimeters(task.lesson)
