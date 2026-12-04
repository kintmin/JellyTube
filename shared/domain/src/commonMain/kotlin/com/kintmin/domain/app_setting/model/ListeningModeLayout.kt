package com.kintmin.domain.app_setting.model

/** 감상모드의 배치. 플레이리스트와 무관하게 앱 전체에 하나다. */
data class ListeningModeLayout(
    val cover: ListeningModeCover,
    val lyrics: ListeningModePanel,
    val lyricsLineCount: Int,
    val playbackBar: ListeningModePanel,
    val pinsLyrics: Boolean,
    val pinsPlaybackBar: Boolean,
    val pinsDisc: Boolean,
) {
    companion object {
        val DEFAULT = ListeningModeLayout(
            cover = ListeningModeCover(zoom = 1f, centerX = 0.5f, centerY = 0.5f),
            lyrics = ListeningModePanel(x = 0.05f, y = 0.22f, width = 0.42f),
            lyricsLineCount = 3,
            playbackBar = ListeningModePanel(x = 0.05f, y = 0.8f, width = 0.42f),
            pinsLyrics = false,
            pinsPlaybackBar = false,
            pinsDisc = false,
        )
    }
}
