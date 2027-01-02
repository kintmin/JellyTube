package com.kintmin.domain.ear_training.usecase

import com.kintmin.domain.ear_training.model.ArcadeGame
import com.kintmin.domain.ear_training.model.EarTrainingMode
import com.kintmin.domain.ear_training.repository.AnsweredQuestionRepository
import kotlinx.coroutines.flow.first

/** 하나만 골라 마지막으로 한 게임. 섞어서 한 판만 했으면 null 이다. */
class FetchLastArcadeGameUseCase constructor(
    private val answeredQuestionRepository: AnsweredQuestionRepository,
) {
    suspend operator fun invoke(): ArcadeGame? = answeredQuestionRepository.getAnsweredSessionListFlow().first()
        .filter { it.mode == EarTrainingMode.ARCADE_GAME }
        .maxByOrNull { it.startedAtMillis }
        ?.lesson?.questions?.game
}
