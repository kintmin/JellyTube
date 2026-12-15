package com.kintmin.domain.listening_mode.model

/** 감상모드의 배치. 플레이리스트와 무관하게 앱 전체에 하나다. */
data class ListeningModeLayout(
    val cover: ListeningModeCover,
    val lyrics: ListeningModePanel,
    val lyricsLineCount: Int,
    val playbackBar: ListeningModePanel,
    /** 재생바를 시간 글자로 띄울 때의 자리. 막대와 크기 범위가 달라 자리를 따로 기억한다. */
    val playbackTime: ListeningModePanel,
    val playbackBarStyle: ListeningModePlaybackBarStyle,
    val clock: ListeningModePanel,
    val texts: List<ListeningModeText>,
    val shown: Set<ListeningModePin>,
    val effects: ListeningModeEffects,
) {
    fun shows(pin: ListeningModePin): Boolean = pin in shown

    companion object {
        val DEFAULT = ListeningModeLayout(
            cover = ListeningModeCover(zoom = 1f, centerX = 0.5f, centerY = 0.5f),
            lyrics = ListeningModePanel(x = 0.05f, y = 0.22f, width = 0.42f),
            lyricsLineCount = 3,
            playbackBar = ListeningModePanel(x = 0.05f, y = 0.8f, width = 0.42f),
            playbackTime = ListeningModePanel(x = 0.05f, y = 0.8f, width = 0.18f),
            playbackBarStyle = ListeningModePlaybackBarStyle.BAR,
            clock = ListeningModePanel(x = 0.41f, y = 0.04f, width = 0.18f),
            texts = emptyList(),
            shown = setOf(ListeningModePin.LYRICS, ListeningModePin.PLAYBACK_BAR, ListeningModePin.DISC),
            effects = ListeningModeEffects(
                weather = ListeningModeWeather.RAIN,
                screen = ListeningModeScreenEffect.NONE,
                camera = ListeningModeCamera.NONE,
            ),
        )
    }
}
