package com.kintmin.presentation.ui.player_bar

import com.kintmin.presentation.mvi.QueueThrottledIntent

sealed interface PlayerBarIntent {
    data object OnClickPlayOrPauseButton : PlayerBarIntent, QueueThrottledIntent
    data object OnRefreshMediaData: PlayerBarIntent
}
