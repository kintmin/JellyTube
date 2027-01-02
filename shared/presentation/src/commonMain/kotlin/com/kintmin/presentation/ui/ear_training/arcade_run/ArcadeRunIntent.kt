package com.kintmin.presentation.ui.ear_training.arcade_run

import com.kintmin.domain.ear_training.model.CueSound
import com.kintmin.domain.ear_training.model.RhythmHit
import com.kintmin.presentation.mvi.ThrottledIntent
import com.kintmin.presentation.ui.ear_training.common.MissedSound

sealed interface ArcadeRunIntent {

    /** 누르면 바로 답이 된다. */
    data class OnClickChoice(val index: Int) : ArcadeRunIntent

    data class OnClickCell(val hit: RhythmHit) : ArcadeRunIntent

    /** 채운 칸으로 답한다. */
    data object OnClickConfirm : ArcadeRunIntent
    data object OnClickListenAgain : ArcadeRunIntent

    /** 소개나 풀이를 건너뛴다. */
    data object OnClickSkip : ArcadeRunIntent, ThrottledIntent

    /** 이 버튼이 있던 자리에 건너뛰기가 놓여, 두 번 눌리면 첫 소개를 듣지 못한다. */
    data object OnClickRestart : ArcadeRunIntent, ThrottledIntent {
        override val throttleKey: Any get() = OnClickSkip
    }

    /** 마치거나 그만둘 때 바다 생물이 자라거나 바뀌는 연출이 보이기 시작했다. 그림에 맞춰 [sound] 를 낸다. */
    data class OnStartScene(val sound: CueSound) : ArcadeRunIntent

    data object OnSkipScene : ArcadeRunIntent

    /** 끝난 판에서 틀린 소리를 다시 듣거나, 울리고 있으면 멈춘다. */
    data class OnClickMissedSound(val sound: MissedSound) : ArcadeRunIntent

    data object OnPause : ArcadeRunIntent
    data object OnResume : ArcadeRunIntent

    /** 멈춘 채 나간다. 다이얼로그가 닫히며 [OnResume] 이 뒤따라온다. */
    data object OnQuit : ArcadeRunIntent
}
