package com.kintmin.domain.ear_training.usecase

import com.kintmin.domain.ear_training.repository.AnsweredQuestionRepository
import com.kintmin.domain.ear_training.rule.choiceExamBestsOf
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** 듣고 고르기 시험의 단계마다 가장 높은 점수. 끝까지 본 적이 없는 단계는 없다. */
class FetchChoiceExamBestFlowUseCase constructor(
    private val answeredQuestionRepository: AnsweredQuestionRepository,
) {
    operator fun invoke(): Flow<Map<Int, Int>> = answeredQuestionRepository.getAnsweredSessionListFlow().map(::choiceExamBestsOf)
}
