package com.kintmin.domain.ear_training.usecase

import com.kintmin.domain.ear_training.model.ArcadeGame
import com.kintmin.domain.ear_training.model.EarTrainingMode
import com.kintmin.domain.ear_training.repository.AnsweredQuestionRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** 게임마다 한 판에서 가장 많이 맞힌 수. 열쇠가 null 이면 섞어서 한 판이고, 해 보지 않은 것은 없다. */
class FetchArcadeBestFlowUseCase constructor(
    private val answeredQuestionRepository: AnsweredQuestionRepository,
) {
    operator fun invoke(): Flow<Map<ArcadeGame?, Int>> = answeredQuestionRepository.getAnsweredSessionListFlow().map { sessions ->
        val best = mutableMapOf<ArcadeGame?, Int>()
        sessions.forEach { session ->
            val game = when (session.mode) {
                EarTrainingMode.ARCADE_MIX -> null
                EarTrainingMode.ARCADE_GAME -> session.lesson.questions.game
                EarTrainingMode.LESSON, EarTrainingMode.REVIEW, EarTrainingMode.CONFUSED_PAIR -> return@forEach
            }
            best[game] = maxOf(best[game] ?: 0, session.correctCount)
        }
        best
    }
}
