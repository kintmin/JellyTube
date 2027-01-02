package com.kintmin.presentation.ui.ear_training.training_run

import com.kintmin.domain.ear_training.model.EarTestPart
import com.kintmin.presentation.mvi.ThrottledIntent
import com.kintmin.presentation.ui.ear_training.common.MissedSound
import com.kintmin.presentation.ui.ear_training.common.question.AnswerIntent

sealed interface TrainingRunIntent {

    /** 듣기, 확인, 다음 문제가 한 버튼이다. 두 번 눌리면 채점 결과를 보기 전에 다음 문제로 넘어간다. */
    data object OnClickProceed : TrainingRunIntent, ThrottledIntent

    data class OnClickListen(val part: EarTestPart) : TrainingRunIntent

    data object OnClickRestart : TrainingRunIntent, ThrottledIntent

    /** 끝난 뒤에 바다 생물이 자라는 것이 보이기 시작했다. */
    data object OnStartGrowing : TrainingRunIntent

    /** 끝난 뒤에 틀린 소리를 다시 듣거나, 울리고 있으면 멈춘다. */
    data class OnClickMissedSound(val sound: MissedSound) : TrainingRunIntent

    data object OnStop : TrainingRunIntent

    /** 채점한 뒤에는 그 소리를 낸다. */
    data class OnAnswer(val answer: AnswerIntent) : TrainingRunIntent
}
