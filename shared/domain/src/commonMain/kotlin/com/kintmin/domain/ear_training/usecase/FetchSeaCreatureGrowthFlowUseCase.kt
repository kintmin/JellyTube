package com.kintmin.domain.ear_training.usecase

import com.kintmin.domain.ear_training.model.SeaCreatureGrowth
import com.kintmin.domain.ear_training.repository.AnsweredQuestionRepository
import com.kintmin.domain.ear_training.rule.growthMillimeters
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** 지금까지 맞힌 것으로 바다 생물이 자란 길이. */
class FetchSeaCreatureGrowthFlowUseCase constructor(
    private val answeredQuestionRepository: AnsweredQuestionRepository,
) {
    operator fun invoke(): Flow<SeaCreatureGrowth> = answeredQuestionRepository.getAnsweredSessionListFlow().map { sessions ->
        SeaCreatureGrowth().grownBy(sessions.sumOf { it.growthMillimeters })
    }
}
