package com.kintmin.presentation.ui.player_detail

import com.kintmin.presentation.mvi.QueueThrottledIntent
import com.kintmin.presentation.mvi.ThrottledIntent


sealed interface PlayerDetailIntent {
    data object OnRefreshMediaData : PlayerDetailIntent
    data object OnClickPlayOrPauseButton : PlayerDetailIntent, QueueThrottledIntent
    data object OnClickPreviousMediaButton : PlayerDetailIntent, QueueThrottledIntent
    data object OnClickNextMediaButton : PlayerDetailIntent, QueueThrottledIntent
    data object OnClickShuffleButton : PlayerDetailIntent
    data object OnClickRepeatButton : PlayerDetailIntent
    data object OnClickRepeatRangeButton : PlayerDetailIntent
    data object OnClickFavoriteButton : PlayerDetailIntent
    data object OnClickLyrics : PlayerDetailIntent
    data class OnClickLyricLine(val index: Int) : PlayerDetailIntent
    data object OnClickLyricsViewerButton : PlayerDetailIntent, ThrottledIntent
    data object OnClickLyricsSearchButton : PlayerDetailIntent, ThrottledIntent
    data object OnClickAddButton : PlayerDetailIntent, ThrottledIntent
    data object OnClickMoreButton : PlayerDetailIntent, ThrottledIntent
    data object OnClickPlayingPlaylistButton : PlayerDetailIntent, ThrottledIntent
    data object OnClickPlaybackSpeedButton : PlayerDetailIntent
    data object OnDismissPlaybackSpeedMenu : PlayerDetailIntent
    data class OnSelectPlaybackSpeed(val speed: Float) : PlayerDetailIntent
    data object OnClickPlaybackPitchButton : PlayerDetailIntent
    data object OnDismissPlaybackPitchMenu : PlayerDetailIntent
    data class OnSelectPlaybackPitchSemitone(val semitone: Int) : PlayerDetailIntent
    data class OnChangeTimeSlider(val duration: Float) : PlayerDetailIntent
    data object OnChangeFinishTimeSlider : PlayerDetailIntent
    data object OnClickSleepTimerButton : PlayerDetailIntent
    data object OnDismissSleepTimerMenu : PlayerDetailIntent
    data class OnSelectSleepTimerMinutes(val minutes: Int) : PlayerDetailIntent
    data object OnStartSleepTimer : PlayerDetailIntent
    data object OnCancelSleepTimer : PlayerDetailIntent
    data object OnClickSleepTimerAnnouncementButton : PlayerDetailIntent
    data object OnDismissSleepTimerAnnouncementMenu : PlayerDetailIntent
    data class OnSelectSleepTimerAnnouncement(val mediaId: Int?) : PlayerDetailIntent
}
