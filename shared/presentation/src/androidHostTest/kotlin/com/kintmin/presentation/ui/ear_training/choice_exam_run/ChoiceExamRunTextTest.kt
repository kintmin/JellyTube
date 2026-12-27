package com.kintmin.presentation.ui.ear_training.choice_exam_run

import com.kintmin.domain.ear_training.model.EarTrainingMode
import com.kintmin.domain.ear_training.model.WrongAnswer
import com.kintmin.domain.ear_training.rule.CHOICE_EXAM_STAGES
import com.kintmin.domain.ear_training.rule.choiceExamLessonsOf
import com.kintmin.domain.ear_training.rule.confusedPairsOf
import com.kintmin.presentation.ui.ear_training.common.EarTestUiState.Phase
import com.kintmin.presentation.ui.ear_training.common.question.answerNames
import com.kintmin.presentation.ui.ear_training.common.question.answeredWith
import com.kintmin.presentation.ui.ear_training.common.question.nextAskedQuestion
import com.kintmin.presentation.ui.ear_training.common.question.pickOneAnswer
import com.kintmin.presentation.ui.ear_training.common.question.updated
import kotlinx.datetime.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Test

class ChoiceExamRunTextTest {

    @Test
    fun `틀린 소리가 오답노트에 담기는 문제만 담았다고 알린다`() {
        CHOICE_EXAM_STAGES.flatMap(::choiceExamLessonsOf).distinct().forEach { lesson ->
            val asked = nextAskedQuestion(lesson.questions, previous = null).updated(phase = Phase.ANSWERING)
            val missed = ExamQuestion(lesson, asked.answeredWith(asked.pickOneAnswer(isCorrect = false)))
            val names = missed.asked.answerNames
            val miss = WrongAnswer(answeredAtMillis = 0, EarTrainingMode.CHOICE_EXAM, lesson, names.answer, names.chosen)

            val isInNote = confusedPairsOf(listOf(miss), passedTrainings = emptyList(), TimeZone.UTC).isNotEmpty()
            assertEquals("$lesson", isInNote, noteTextOf(listOf(missed)) != null)
        }
    }
}
