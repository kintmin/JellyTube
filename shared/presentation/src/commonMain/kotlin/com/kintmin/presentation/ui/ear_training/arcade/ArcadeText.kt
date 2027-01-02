package com.kintmin.presentation.ui.ear_training.arcade

import com.kintmin.domain.ear_training.model.ArcadeGame

internal const val MIX_TITLE = "섞어서 한 판"

internal val ArcadeGame.title: String
    get() = when (this) {
        ArcadeGame.CHORD_KIND -> "어떤 기분일까"
        ArcadeGame.INTERVAL -> "얼마나 높이 뛰었을까"
        ArcadeGame.CADENCE -> "끝났을까 이어질까"
        ArcadeGame.MELODY_VARIATION -> "똑같을까 달라졌을까"
        ArcadeGame.METER -> "셋일까 넷일까"
        ArcadeGame.PITCH -> "무슨 음일까"
        ArcadeGame.DRUM_RHYTHM -> "드럼은 언제 울렸을까"
        ArcadeGame.MELODY_RHYTHM -> "음은 언제 바뀌었을까"
        ArcadeGame.MELODY_CHORD -> "어느 쪽이 어울릴까"
    }

internal fun arcadeBestText(best: Int): String = "최고 ${best}m"
