package com.kintmin.domain.ear_training.model

/**
 * 뱃지를 주는 업적. [levels] 의 값마다 뱃지가 하나씩 있다. [track] 이 있으면 그 갈래의 과를 통과해서 받고, 값은 과의 단계다.
 *
 * 이름이 받은 뱃지에 그대로 저장되므로 있던 것의 이름을 바꾸면 그 업적의 뱃지를 잃는다.
 */
enum class Achievement(val levels: List<Int>, val track: EarLessonTrack? = null) {
    /** 섞어서 한 판에서 내려간 수심. */
    ARCADE_DEPTH(listOf(10, 20, 40, 70, 120)),

    /** 아케이드 한 판에서 틀리지 않고 이어 맞힌 수. */
    ARCADE_HIT_STREAK(listOf(10, 20, 30, 50)),

    /** 모든 게임에서 내려간 수심. */
    EVERY_GAME_DEPTH(listOf(10, 20, 30)),

    /** 이어서 연습한 날. */
    PRACTICE_STREAK(listOf(3, 7, 30, 100)),

    /** 지금까지 맞힌 답. */
    CORRECT_ANSWERS(listOf(100, 1_000, 3_000, 10_000)),

    /** 오답노트에서 뺀 짝. */
    SOLVED_PAIRS(listOf(1, 10, 30, 50)),

    INTERVAL_EAR(EarLessonTrack.INTERVAL),
    CHORD_EAR(EarLessonTrack.CHORD),
    DEGREE_EAR(EarLessonTrack.DEGREE),
    HARMONY_EAR(EarLessonTrack.HARMONY),
    RHYTHM_EAR(EarLessonTrack.RHYTHM),
    MELODY_EAR(EarLessonTrack.MELODY),
    ;

    constructor(track: EarLessonTrack) : this(EarLesson.entries.filter { it.track == track }.map { it.stage }.distinct(), track)
}
