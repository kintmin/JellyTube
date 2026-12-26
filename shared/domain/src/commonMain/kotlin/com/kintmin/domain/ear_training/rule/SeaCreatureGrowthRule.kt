package com.kintmin.domain.ear_training.rule

import com.kintmin.domain.ear_training.model.AnsweredSession
import com.kintmin.domain.ear_training.model.EarTrainingMode

/** 아케이드에서 하나를 맞히면 바다 생물이 자라는 길이. */
private const val ARCADE_HIT_MILLIMETERS = 1

/** 이 판에서 맞힌 것이 바다 생물을 키운 길이. */
val AnsweredSession.growthMillimeters: Int
    get() = when (mode) {
        EarTrainingMode.ARCADE_MIX, EarTrainingMode.ARCADE_GAME -> correctCount * ARCADE_HIT_MILLIMETERS
    }

val ArcadeRun.growthMillimeters: Int get() = hitCount * ARCADE_HIT_MILLIMETERS
