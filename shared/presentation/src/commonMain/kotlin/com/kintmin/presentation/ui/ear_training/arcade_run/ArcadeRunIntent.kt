package com.kintmin.presentation.ui.ear_training.arcade_run

import com.kintmin.domain.ear_training.model.RhythmHit
import com.kintmin.presentation.mvi.ThrottledIntent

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

    data object OnPause : ArcadeRunIntent
    data object OnResume : ArcadeRunIntent

    /** 멈춘 채 나간다. 다이얼로그가 닫히며 [OnResume] 이 뒤따라온다. */
    data object OnQuit : ArcadeRunIntent
}
