package com.kintmin.domain.ear_training.model

/** 문제를 푼 자리. 이름이 기록에 그대로 저장된다. */
enum class EarTrainingMode {
    /** 여러 게임을 섞어서 한 판. */
    ARCADE_MIX,

    /** 게임 하나로 한 판. */
    ARCADE_GAME,

    /** 과를 배워 통과하기. */
    LESSON,

    /** 통과한 과를 되짚기. */
    REVIEW,

    /** 헷갈린 두 소리만 가리기. */
    CONFUSED_PAIR,

    /** 듣고 고르기 시험. */
    CHOICE_EXAM,

    /** 직접 만든 연습. */
    CUSTOM_PRACTICE,
}
