package com.kintmin.presentation.ui.ear_training.training_run

import com.kintmin.domain.ear_training.model.EarTestPart
import com.kintmin.presentation.mvi.ThrottledIntent
import com.kintmin.presentation.ui.ear_training.common.question.AnswerIntent

sealed interface TrainingRunIntent {

    /** 듣기, 확인, 다음 문제가 한 버튼이다. 두 번 눌리면 채점 결과를 보기 전에 다음 문제로 넘어간다. */
    data object OnClickProceed : TrainingRunIntent, ThrottledIntent

    data class OnClickListen(val part: EarTestPart) : TrainingRunIntent

    data object OnClickRestart : TrainingRunIntent, ThrottledIntent

    data object OnStop : TrainingRunIntent

    /** 채점한 뒤에는 그 소리를 낸다. */
    data class OnAnswer(val answer: AnswerIntent) : TrainingRunIntent
}
