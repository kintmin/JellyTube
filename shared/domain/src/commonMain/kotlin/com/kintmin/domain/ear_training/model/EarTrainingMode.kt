package com.kintmin.domain.ear_training.model

/** 문제를 푼 자리. 이름이 기록에 그대로 저장된다. */
enum class EarTrainingMode {
    /** 여러 게임을 섞어서 한 판. */
    ARCADE_MIX,

    /** 게임 하나로 한 판. */
    ARCADE_GAME,
}
