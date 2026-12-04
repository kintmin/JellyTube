package com.kintmin.domain.app_setting.model

/** 전체화면의 배치. 플레이리스트와 무관하게 앱 전체에 하나다. */
data class FullscreenLayout(
    val cover: FullscreenCover,
    val lyrics: FullscreenPanel,
    val lyricsLineCount: Int,
    val playbackBar: FullscreenPanel,
    val pinsLyrics: Boolean,
    val pinsPlaybackBar: Boolean,
    val pinsDisc: Boolean,
) {
    companion object {
        val DEFAULT = FullscreenLayout(
            cover = FullscreenCover(zoom = 1f, centerX = 0.5f, centerY = 0.5f),
            lyrics = FullscreenPanel(x = 0.05f, y = 0.22f, width = 0.42f),
            lyricsLineCount = 3,
            playbackBar = FullscreenPanel(x = 0.05f, y = 0.8f, width = 0.42f),
            pinsLyrics = false,
            pinsPlaybackBar = false,
            pinsDisc = false,
        )
    }
}
