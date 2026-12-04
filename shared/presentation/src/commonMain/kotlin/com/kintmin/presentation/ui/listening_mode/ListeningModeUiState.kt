package com.kintmin.presentation.ui.listening_mode

import com.kintmin.domain.app_setting.model.ListeningModeLayout
import com.kintmin.domain.app_setting.model.ListeningModePin
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

data class ListeningModeUiState(
    val coverImagePath: String?,
    /** 표지 경로를 읽었는지. 표지가 없는 플레이리스트면 경로가 null 인 채로 true 다. */
    val isCoverLoaded: Boolean = false,
    val mediaId: Int?,
    val isPlaying: Boolean,
    val position: Duration,
    val duration: Duration,
    /** 재생 순서. 섞기가 켜져 있으면 섞인 순서다. */
    val tracks: List<ListeningModeTrackUiState>,
    /** [tracks] 안에서 지금 곡의 자리. 모르면 -1. */
    val currentTrackIndex: Int,
    /** 싱크 있는 가사만 담는다. 싱크가 없으면 비어 있다. */
    val lyricLines: List<ListeningModeLyricLineUiState>,
    val activeLyricIndex: Int,
    val layout: ListeningModeLayout,
    val isChromeVisible: Boolean = true,
    val isEditing: Boolean = false,
) {
    val showsLyrics: Boolean get() = layout.shows(ListeningModePin.LYRICS)
    val showsPlaybackBar: Boolean get() = layout.shows(ListeningModePin.PLAYBACK_BAR)
    val showsDisc: Boolean get() = layout.shows(ListeningModePin.DISC)
    val showsClock: Boolean get() = layout.shows(ListeningModePin.CLOCK)

    companion object {
        fun getMock() = ListeningModeUiState(
            coverImagePath = null,
            mediaId = 3,
            isPlaying = true,
            position = 72.seconds,
            duration = 228.seconds,
            tracks = (1..6).map {
                ListeningModeTrackUiState(mediaId = it, title = "비 오는 날의 노래 $it", artist = "아티스트 $it", artworkPath = null)
            },
            currentTrackIndex = 2,
            lyricLines = listOf(
                ListeningModeLyricLineUiState("창밖에 비가 내리면", null),
                ListeningModeLyricLineUiState("너의 목소리가 들려", "I hear your voice"),
                ListeningModeLyricLineUiState("젖은 길 위로 걸어가", null),
            ),
            activeLyricIndex = 1,
            layout = ListeningModeLayout.DEFAULT,
        )
    }
}

data class ListeningModeTrackUiState(
    val mediaId: Int,
    val title: String,
    val artist: String,
    val artworkPath: String?,
)

data class ListeningModeLyricLineUiState(
    val text: String,
    val translation: String?,
)
