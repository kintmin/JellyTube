package com.kintmin.presentation.ui.ear_training.arcade_run

import com.kintmin.domain.ear_training.model.ArcadeStage
import com.kintmin.domain.ear_training.model.ChoiceQuestion
import com.kintmin.domain.ear_training.model.LessonQuestions
import com.kintmin.domain.ear_training.rule.nextChoiceQuestion
import com.kintmin.presentation.ui.ear_training.common.EarTestUiState
import com.kintmin.presentation.ui.ear_training.common.question.AskedQuestion
import com.kintmin.presentation.ui.ear_training.common.question.nextAskedQuestion
import com.kintmin.presentation.ui.ear_training.common.question.updated

/** 아케이드가 묻는 문제와 고른 답. */
sealed interface ArcadeQuestion {

    val isCorrect: Boolean

    /** 누르면 바로 답이 되는 문제. [chosen] 은 답한 보기의 자리다. */
    data class Choice(val question: ChoiceQuestion, val chosen: Int? = null) : ArcadeQuestion {
        override val isCorrect: Boolean get() = chosen == question.answerIndex
    }

    /** 칸을 채우고 확인을 눌러 답하는 문제. */
    data class Grid(val asked: AskedQuestion.Rhythm) : ArcadeQuestion {
        override val isCorrect: Boolean get() = asked.state.isCorrect
    }
}

/** [stage] 의 다음 문제. [previous] 를 외워 풀지 못하게 낸다. */
internal fun nextArcadeQuestion(stage: ArcadeStage, previous: ArcadeQuestion?): ArcadeQuestion =
    if (stage.questions is LessonQuestions.Rhythms) {
        val asked = nextAskedQuestion(stage.questions, (previous as? ArcadeQuestion.Grid)?.asked)
        ArcadeQuestion.Grid(asked.updated(phase = EarTestUiState.Phase.ANSWERING) as AskedQuestion.Rhythm)
    } else {
        ArcadeQuestion.Choice(
            nextChoiceQuestion(stage.questions, (previous as? ArcadeQuestion.Choice)?.question, stage.keepsTonic),
        )
    }
