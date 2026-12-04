package com.kintmin.presentation.ui.fullscreen

import com.kintmin.domain.app_setting.model.FullscreenLayout
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

data class FullscreenUiState(
    val coverImagePath: String?,
    val mediaId: Int?,
    val isPlaying: Boolean,
    val position: Duration,
    val duration: Duration,
    /** 재생 순서. 섞기가 켜져 있으면 섞인 순서다. */
    val tracks: List<FullscreenTrackUiState>,
    /** [tracks] 안에서 지금 곡의 자리. 모르면 -1. */
    val currentTrackIndex: Int,
    /** 싱크 있는 가사만 담는다. 싱크가 없으면 비어 있다. */
    val lyricLines: List<FullscreenLyricLineUiState>,
    val activeLyricIndex: Int,
    val layout: FullscreenLayout,
    val isChromeVisible: Boolean = true,
    val isEditing: Boolean = false,
) {
    /** 조작부가 떠 있거나 편집 중이면 모두 보인다. 아니면 "항상 보이기" 를 켠 것만 남는다. */
    val showsLyrics: Boolean get() = isChromeVisible || isEditing || layout.pinsLyrics
    val showsPlaybackBar: Boolean get() = isChromeVisible || isEditing || layout.pinsPlaybackBar
    val showsDisc: Boolean get() = isChromeVisible || isEditing || layout.pinsDisc

    companion object {
        fun getMock() = FullscreenUiState(
            coverImagePath = null,
            mediaId = 3,
            isPlaying = true,
            position = 72.seconds,
            duration = 228.seconds,
            tracks = (1..6).map {
                FullscreenTrackUiState(mediaId = it, title = "비 오는 날의 노래 $it", artist = "아티스트 $it", artworkPath = null)
            },
            currentTrackIndex = 2,
            lyricLines = listOf(
                FullscreenLyricLineUiState("창밖에 비가 내리면", null),
                FullscreenLyricLineUiState("너의 목소리가 들려", "I hear your voice"),
                FullscreenLyricLineUiState("젖은 길 위로 걸어가", null),
            ),
            activeLyricIndex = 1,
            layout = FullscreenLayout.DEFAULT,
        )
    }
}

data class FullscreenTrackUiState(
    val mediaId: Int,
    val title: String,
    val artist: String,
    val artworkPath: String?,
)

data class FullscreenLyricLineUiState(
    val text: String,
    val translation: String?,
)
