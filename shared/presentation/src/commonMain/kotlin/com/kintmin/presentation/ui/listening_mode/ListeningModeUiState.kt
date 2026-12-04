package com.kintmin.presentation.ui.listening_mode

import com.kintmin.domain.app_setting.model.ListeningModeLayout
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

data class ListeningModeUiState(
    val coverImagePath: String?,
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
    /** "항상 보이기" 를 켠 것만 보인다. 끈 것은 자리를 잡을 수 있게 편집 중에만 보인다. */
    val showsLyrics: Boolean get() = isEditing || layout.pinsLyrics
    val showsPlaybackBar: Boolean get() = isEditing || layout.pinsPlaybackBar
    val showsDisc: Boolean get() = isEditing || layout.pinsDisc
    val showsClock: Boolean get() = isEditing || layout.pinsClock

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
