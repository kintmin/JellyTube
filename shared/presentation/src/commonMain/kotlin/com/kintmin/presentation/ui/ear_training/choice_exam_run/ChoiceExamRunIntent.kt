package com.kintmin.presentation.ui.ear_training.choice_exam_run

import com.kintmin.domain.ear_training.model.CueSound
import com.kintmin.presentation.mvi.ThrottledIntent
import com.kintmin.presentation.ui.ear_training.common.question.AnswerIntent

sealed interface ChoiceExamRunIntent {

    /** 듣기와 다음이 한 버튼이다. */
    data object OnClickProceed : ChoiceExamRunIntent, ThrottledIntent

    data class OnAnswer(val answer: AnswerIntent) : ChoiceExamRunIntent

    /** 마치거나 그만둘 때 바다 생물이 자라거나 바뀌는 연출이 보이기 시작했다. 그림에 맞춰 [sound] 를 낸다. */
    data class OnStartScene(val sound: CueSound) : ChoiceExamRunIntent

    data object OnSkipScene : ChoiceExamRunIntent

    /** 결과에서 틀린 문제를 다시 듣는다. */
    data class OnClickReplay(val index: Int) : ChoiceExamRunIntent

    data object OnClickRestart : ChoiceExamRunIntent, ThrottledIntent

    data object OnStop : ChoiceExamRunIntent
}
