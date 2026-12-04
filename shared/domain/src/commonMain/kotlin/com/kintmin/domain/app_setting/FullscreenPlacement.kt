package com.kintmin.domain.app_setting

import com.kintmin.domain.app_setting.model.FullscreenCover
import com.kintmin.domain.app_setting.model.FullscreenPanel
import kotlin.math.abs

/** 전체화면 배치를 화면 안에 두는 규칙. 무엇을 옮기든 화면 밖으로 나가지 않고, 표지에는 빈 곳이 생기지 않는다. */
object FullscreenPlacement {
    const val MIN_ZOOM = 1f
    const val MAX_ZOOM = 4f
    const val MIN_PANEL_WIDTH = 0.2f

    /** 짝수면 가운데 줄이 없다. */
    val LYRICS_LINE_COUNTS = listOf(1, 3, 5)

    fun snapLyricsLineCount(lines: Float): Int = LYRICS_LINE_COUNTS.minBy { abs(it - lines) }

    /** [heightFraction] 은 지금 그려진 조작부의 높이(화면 대비)다. */
    fun clampPanel(panel: FullscreenPanel, heightFraction: Float): FullscreenPanel {
        val width = panel.width.coerceIn(MIN_PANEL_WIDTH, 1f)
        val height = heightFraction.coerceIn(0f, 1f)
        return FullscreenPanel(
            x = panel.x.coerceIn(0f, 1f - width),
            y = panel.y.coerceIn(0f, 1f - height),
            width = width,
        )
    }

    /**
     * 비율이 다른 화면에서도 표지가 화면을 꽉 채우도록 가운데 점을 끌어 맞춘다.
     * 비율은 모두 너비 ÷ 높이다.
     */
    fun clampCover(cover: FullscreenCover, screenAspect: Float, coverAspect: Float): FullscreenCover {
        val zoom = cover.zoom.coerceIn(MIN_ZOOM, MAX_ZOOM)
        // 꽉 채운 크기에서 화면이 덮는 표지의 몫. 남는 쪽이 1 보다 작아진다.
        val visibleWidth = (if (screenAspect >= coverAspect) 1f else screenAspect / coverAspect) / zoom
        val visibleHeight = (if (screenAspect >= coverAspect) coverAspect / screenAspect else 1f) / zoom
        return FullscreenCover(
            zoom = zoom,
            centerX = cover.centerX.coerceIn(visibleWidth / 2, 1f - visibleWidth / 2),
            centerY = cover.centerY.coerceIn(visibleHeight / 2, 1f - visibleHeight / 2),
        )
    }
}
