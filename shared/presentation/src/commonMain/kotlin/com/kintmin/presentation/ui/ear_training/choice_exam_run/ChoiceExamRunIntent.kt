package com.kintmin.presentation.ui.ear_training.choice_exam_run

import com.kintmin.presentation.mvi.ThrottledIntent
import com.kintmin.presentation.ui.ear_training.common.question.AnswerIntent

sealed interface ChoiceExamRunIntent {

    /** 듣기와 다음이 한 버튼이다. */
    data object OnClickProceed : ChoiceExamRunIntent, ThrottledIntent

    data class OnAnswer(val answer: AnswerIntent) : ChoiceExamRunIntent

    /** 결과에서 바다 생물이 자라는 것이 보이기 시작했다. */
    data object OnStartGrowing : ChoiceExamRunIntent

    /** 결과에서 틀린 문제를 다시 듣는다. */
    data class OnClickReplay(val index: Int) : ChoiceExamRunIntent

    data object OnClickRestart : ChoiceExamRunIntent, ThrottledIntent

    data object OnStop : ChoiceExamRunIntent
}
