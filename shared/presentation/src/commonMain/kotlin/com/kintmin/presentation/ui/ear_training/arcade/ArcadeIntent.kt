package com.kintmin.presentation.ui.ear_training.arcade

import com.kintmin.domain.ear_training.model.ArcadeGame

sealed interface ArcadeIntent {

    /** [game] 이 null 이면 섞어서 한 판이다. */
    data class OnSelectGame(val game: ArcadeGame?) : ArcadeIntent

    data class OnClickSample(val index: Int) : ArcadeIntent
    data object OnStop : ArcadeIntent
}
