package com.kintmin.presentation.ui.playlist_detail.header

import com.kintmin.presentation.mvi.QueueThrottledIntent
import com.kintmin.presentation.mvi.ThrottledIntent

sealed interface PlaylistDetailHeaderIntent {
    data object OnClickShuffle: PlaylistDetailHeaderIntent
    data object OnClickRepeat: PlaylistDetailHeaderIntent
    data object OnClickAdd : PlaylistDetailHeaderIntent, ThrottledIntent
    data object OnClickEdit : PlaylistDetailHeaderIntent, ThrottledIntent
    data object OnClickPlay : PlaylistDetailHeaderIntent, QueueThrottledIntent
}