package com.kintmin.domain.ear_training.rule

import com.kintmin.domain.ear_training.model.AnsweredSession
import com.kintmin.domain.ear_training.model.ArcadeGame
import com.kintmin.domain.ear_training.model.EarTrainingMode

/** 게임마다 한 판에서 가장 많이 맞힌 수. 열쇠가 null 이면 섞어서 한 판이고, 해 보지 않은 것은 없다. */
fun arcadeBestsOf(sessions: List<AnsweredSession>): Map<ArcadeGame?, Int> {
    val bests = mutableMapOf<ArcadeGame?, Int>()
    sessions.forEach { session ->
        val game = when (session.mode) {
            EarTrainingMode.ARCADE_MIX -> null
            EarTrainingMode.ARCADE_GAME -> session.lesson?.questions?.game ?: return@forEach
            EarTrainingMode.LESSON,
            EarTrainingMode.REVIEW,
            EarTrainingMode.CONFUSED_PAIR,
            EarTrainingMode.CHOICE_EXAM,
            EarTrainingMode.CUSTOM_PRACTICE,
            -> return@forEach
        }
        bests[game] = maxOf(bests[game] ?: 0, session.correctCount)
    }
    return bests
}
