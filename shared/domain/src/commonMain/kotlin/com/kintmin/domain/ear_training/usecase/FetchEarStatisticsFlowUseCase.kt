package com.kintmin.domain.ear_training.usecase

import com.kintmin.domain.common.startOfDayMillis
import com.kintmin.domain.common.todayLocalDate
import com.kintmin.domain.ear_training.model.EarStatistics
import com.kintmin.domain.ear_training.repository.AnsweredQuestionRepository
import com.kintmin.domain.ear_training.rule.earStatisticsOf
import com.kintmin.domain.ear_training.rule.statisticsStartOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.datetime.TimeZone

/** 최근에 듣고 고른 답에서 셈한 종류마다의 통계. */
class FetchEarStatisticsFlowUseCase constructor(
    private val answeredQuestionRepository: AnsweredQuestionRepository,
) {
    operator fun invoke(): Flow<List<EarStatistics>> {
        val timeZone = TimeZone.currentSystemDefault()
        val today = todayLocalDate(timeZone)
        return answeredQuestionRepository.getChoiceAnswerListFlow(statisticsStartOf(today).startOfDayMillis(timeZone))
            .map { earStatisticsOf(it, today, timeZone) }
            .flowOn(Dispatchers.Default)
    }
}
