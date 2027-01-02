package com.kintmin.presentation.ui.ear_training.custom_practice_run

import com.kintmin.domain.ear_training.model.CueSound
import com.kintmin.domain.ear_training.model.EarTestPart
import com.kintmin.presentation.mvi.ThrottledIntent
import com.kintmin.presentation.ui.ear_training.common.question.AnswerIntent

sealed interface CustomPracticeRunIntent {

    /** 듣기, 확인, 다음 문제가 한 버튼이다. 두 번 눌리면 채점 결과를 보기 전에 다음 문제로 넘어간다. */
    data object OnClickProceed : CustomPracticeRunIntent, ThrottledIntent

    data class OnClickListen(val part: EarTestPart) : CustomPracticeRunIntent

    /** 채점한 뒤에는 그 소리를 낸다. */
    data class OnAnswer(val answer: AnswerIntent) : CustomPracticeRunIntent

    data object OnClickRestart : CustomPracticeRunIntent, ThrottledIntent

    /** 마치거나 그만둘 때 바다 생물이 자라거나 바뀌는 연출이 보이기 시작했다. 그림에 맞춰 [sound] 를 낸다. */
    data class OnStartScene(val sound: CueSound) : CustomPracticeRunIntent

    data object OnSkipScene : CustomPracticeRunIntent

    data object OnStop : CustomPracticeRunIntent
}
