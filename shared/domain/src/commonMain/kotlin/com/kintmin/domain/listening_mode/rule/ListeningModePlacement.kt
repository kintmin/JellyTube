package com.kintmin.domain.listening_mode.rule

import com.kintmin.domain.listening_mode.model.ListeningModeCover
import com.kintmin.domain.listening_mode.model.ListeningModePanel
import com.kintmin.domain.listening_mode.model.ListeningModeSnap
import kotlin.math.abs

/** 감상모드 배치를 화면 안에 두는 규칙. 무엇을 옮기든 화면 밖으로 나가지 않고, 표지에는 빈 곳이 생기지 않는다. */
object ListeningModePlacement {
    const val MIN_ZOOM = 1f
    const val MAX_ZOOM = 4f
    const val MIN_PANEL_WIDTH = 0.2f

    /** 시계와 글씨는 너비가 곧 글자 크기다. 너무 작으면 읽히지 않고 너무 크면 표지를 가린다. */
    const val TEXT_MIN_WIDTH = 0.1f
    const val TEXT_MAX_WIDTH = 0.45f

    /** 짝수면 가운데 줄이 없다. */
    val LYRICS_LINE_COUNTS = listOf(1, 3, 5)

    fun snapLyricsLineCount(lines: Float): Int = LYRICS_LINE_COUNTS.minBy { abs(it - lines) }

    /** [heightFraction] 은 지금 그려진 조작부의 높이(화면 대비)다. */
    fun clampPanel(
        panel: ListeningModePanel,
        heightFraction: Float,
        minWidth: Float = MIN_PANEL_WIDTH,
        maxWidth: Float = 1f,
    ): ListeningModePanel {
        val width = panel.width.coerceIn(minWidth, maxWidth)
        val height = heightFraction.coerceIn(0f, 1f)
        return ListeningModePanel(
            x = panel.x.coerceIn(0f, 1f - width),
            y = panel.y.coerceIn(0f, 1f - height),
            width = width,
        )
    }

    /**
     * 조작부의 가운데가 화면 가운데에서 [thresholdX]·[thresholdY](화면 대비) 안이면 가운데에 붙인다.
     * 끄는 동안 손가락이 간 자리를 그대로 넘겨야 한다 — 붙인 자리를 다시 넘기면 붙은 채 빠져나오지 못한다.
     */
    fun snapToCenter(
        panel: ListeningModePanel,
        heightFraction: Float,
        thresholdX: Float,
        thresholdY: Float,
    ): ListeningModeSnap {
        val centeredX = abs(panel.x + panel.width / 2 - 0.5f) <= thresholdX
        val centeredY = abs(panel.y + heightFraction / 2 - 0.5f) <= thresholdY
        return ListeningModeSnap(
            panel = panel.copy(
                x = if (centeredX) 0.5f - panel.width / 2 else panel.x,
                y = if (centeredY) 0.5f - heightFraction / 2 else panel.y,
            ),
            isCenteredX = centeredX,
            isCenteredY = centeredY,
        )
    }

    /**
     * 비율이 다른 화면에서도 표지가 화면을 꽉 채우도록 가운데 점을 끌어 맞춘다.
     * 비율은 모두 너비 ÷ 높이다.
     */
    fun clampCover(cover: ListeningModeCover, screenAspect: Float, coverAspect: Float): ListeningModeCover {
        val zoom = cover.zoom.coerceIn(MIN_ZOOM, MAX_ZOOM)
        val (visibleWidth, visibleHeight) = visibleCoverFraction(zoom, screenAspect, coverAspect)
        return ListeningModeCover(
            zoom = zoom,
            centerX = cover.centerX.coerceIn(visibleWidth / 2, 1f - visibleWidth / 2),
            centerY = cover.centerY.coerceIn(visibleHeight / 2, 1f - visibleHeight / 2),
        )
    }

    /**
     * 화면을 끈 만큼 표지를 따라 옮기고 [zoomBy] 만큼 확대한다. [dx]·[dy] 는 화면 대비 비율이다.
     * 표지는 손가락을 따라가므로 가운데 점은 반대로 움직인다.
     */
    fun moveCover(
        cover: ListeningModeCover,
        dx: Float,
        dy: Float,
        zoomBy: Float,
        screenAspect: Float,
        coverAspect: Float,
    ): ListeningModeCover {
        val zoom = (cover.zoom * zoomBy).coerceIn(MIN_ZOOM, MAX_ZOOM)
        val (visibleWidth, visibleHeight) = visibleCoverFraction(zoom, screenAspect, coverAspect)
        return clampCover(
            ListeningModeCover(zoom, cover.centerX - dx * visibleWidth, cover.centerY - dy * visibleHeight),
            screenAspect,
            coverAspect,
        )
    }

    /** 꽉 채운 크기에 [zoom] 을 얹었을 때 화면이 덮는 표지의 몫(너비, 높이). 남는 쪽이 1 보다 작다. */
    private fun visibleCoverFraction(zoom: Float, screenAspect: Float, coverAspect: Float): Pair<Float, Float> {
        val width = if (screenAspect >= coverAspect) 1f else screenAspect / coverAspect
        val height = if (screenAspect >= coverAspect) coverAspect / screenAspect else 1f
        return (width / zoom) to (height / zoom)
    }
}
