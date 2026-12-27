package com.kintmin.presentation.ui.ear_training.common

import com.kintmin.domain.ear_training.model.AnsweredQuestion
import com.kintmin.domain.ear_training.model.AnsweredSession
import com.kintmin.domain.ear_training.model.ChoiceAnswer
import com.kintmin.domain.ear_training.model.EarTrainingMode
import com.kintmin.domain.ear_training.model.WrongAnswer
import com.kintmin.domain.ear_training.repository.AnsweredQuestionRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

/** 저장하는 데 [savingMillis] 가 걸리고, 판과 틀린 답을 저장한 것에서 셈하는 저장소. */
internal class FakeAnsweredQuestionRepository(private val savingMillis: Long) : AnsweredQuestionRepository {

    val questions = MutableStateFlow(emptyList<AnsweredQuestion>())

    override suspend fun insert(question: AnsweredQuestion): Result<Unit> {
        delay(savingMillis)
        questions.update { it + question }
        return Result.success(Unit)
    }

    override fun getAnsweredSessionListFlow(): Flow<List<AnsweredSession>> = questions.map { questions ->
        questions.groupBy { it.sessionStartedAtMillis }.map { (startedAtMillis, session) ->
            AnsweredSession(
                startedAtMillis = startedAtMillis,
                mode = session.first().mode,
                lesson = session.first().lesson,
                questionCount = session.size,
                correctCount = session.count { it.answer == it.chosen },
            )
        }
    }

    override fun getWrongAnswerListFlow(): Flow<List<WrongAnswer>> = questions.map { questions ->
        questions.filter { it.answer != it.chosen }.mapNotNull { question ->
            question.lesson?.let { WrongAnswer(question.answeredAtMillis, question.mode, it, question.answer, question.chosen) }
        }
    }

    override fun getLongestHitStreakFlow(modes: Set<EarTrainingMode>): Flow<Int> = flowOf(0)

    override fun getChoiceAnswerListFlow(sinceMillis: Long): Flow<List<ChoiceAnswer>> = emptyFlow()
}
