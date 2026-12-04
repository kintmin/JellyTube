package com.kintmin.domain

import com.kintmin.domain.app_setting.ListeningModePlacement
import com.kintmin.domain.app_setting.model.ListeningModeCover
import com.kintmin.domain.app_setting.model.ListeningModePanel
import org.junit.Assert.assertEquals
import org.junit.Test

class ListeningModePlacementTest {

    @Test
    fun `가사 줄 수는 가장 가까운 홀수로 맞춘다`() {
        assertEquals(1, ListeningModePlacement.snapLyricsLineCount(0.2f))
        assertEquals(3, ListeningModePlacement.snapLyricsLineCount(2.1f))
        assertEquals(5, ListeningModePlacement.snapLyricsLineCount(4.2f))
        assertEquals(5, ListeningModePlacement.snapLyricsLineCount(9f))
    }

    @Test
    fun `조작부는 화면 밖으로 나가지 않는다`() {
        val clamped = ListeningModePlacement.clampPanel(ListeningModePanel(x = 0.9f, y = -0.2f, width = 0.4f), heightFraction = 0.3f)

        assertEquals(ListeningModePanel(x = 0.6f, y = 0f, width = 0.4f), clamped)
    }

    @Test
    fun `조작부는 아래쪽으로도 높이만큼 남긴다`() {
        val clamped = ListeningModePlacement.clampPanel(ListeningModePanel(x = 0.1f, y = 0.95f, width = 0.4f), heightFraction = 0.2f)

        assertEquals(0.8f, clamped.y, 1e-6f)
    }

    @Test
    fun `조작부 너비는 하한과 화면 너비 사이다`() {
        assertEquals(ListeningModePlacement.MIN_PANEL_WIDTH, ListeningModePlacement.clampPanel(ListeningModePanel(0f, 0f, 0.01f), 0.1f).width)
        assertEquals(1f, ListeningModePlacement.clampPanel(ListeningModePanel(0f, 0f, 3f), 0.1f).width)
    }

    @Test
    fun `가로 화면에 정사각 표지는 위아래만 움직일 수 있다`() {
        // 2:1 화면에 1:1 표지를 꽉 채우면 표지의 위아래 절반만 보인다.
        val clamped = ListeningModePlacement.clampCover(ListeningModeCover(zoom = 1f, centerX = 0.1f, centerY = 0.1f), screenAspect = 2f, coverAspect = 1f)

        assertEquals(0.5f, clamped.centerX, 1e-6f)
        assertEquals(0.25f, clamped.centerY, 1e-6f)
    }

    @Test
    fun `확대하면 움직일 수 있는 범위가 넓어진다`() {
        val clamped = ListeningModePlacement.clampCover(ListeningModeCover(zoom = 2f, centerX = 0f, centerY = 1f), screenAspect = 2f, coverAspect = 1f)

        assertEquals(0.25f, clamped.centerX, 1e-6f)
        assertEquals(0.875f, clamped.centerY, 1e-6f)
    }

    @Test
    fun `꽉 찬 크기보다 작게 줄일 수 없다`() {
        val clamped = ListeningModePlacement.clampCover(ListeningModeCover(zoom = 0.5f, centerX = 0.5f, centerY = 0.5f), screenAspect = 2f, coverAspect = 1f)

        assertEquals(ListeningModePlacement.MIN_ZOOM, clamped.zoom)
    }

    @Test
    fun `표지는 손가락을 따라 움직인다`() {
        // 2:1 화면의 정사각 표지는 높이의 절반만 보인다. 화면 높이만큼 아래로 끌면 가운데 점은 그 절반만큼 올라간다.
        val moved = ListeningModePlacement.moveCover(
            ListeningModeCover(zoom = 1f, centerX = 0.5f, centerY = 0.6f),
            dx = 0f, dy = 0.2f, zoomBy = 1f, screenAspect = 2f, coverAspect = 1f,
        )

        assertEquals(0.5f, moved.centerY, 1e-6f)
    }

    @Test
    fun `끌어도 빈 곳이 보이는 데까지는 가지 않는다`() {
        val moved = ListeningModePlacement.moveCover(
            ListeningModeCover(zoom = 1f, centerX = 0.5f, centerY = 0.5f),
            dx = 0f, dy = 5f, zoomBy = 1f, screenAspect = 2f, coverAspect = 1f,
        )

        assertEquals(0.25f, moved.centerY, 1e-6f)
    }

    @Test
    fun `벌리면 확대하고 상한에서 멈춘다`() {
        val moved = ListeningModePlacement.moveCover(
            ListeningModeCover(zoom = 3f, centerX = 0.5f, centerY = 0.5f),
            dx = 0f, dy = 0f, zoomBy = 2f, screenAspect = 2f, coverAspect = 1f,
        )

        assertEquals(ListeningModePlacement.MAX_ZOOM, moved.zoom)
    }

    @Test
    fun `시계는 정해 준 너비 범위 안에서만 커지고 작아진다`() {
        val min = ListeningModePlacement.CLOCK_MIN_WIDTH
        val max = ListeningModePlacement.CLOCK_MAX_WIDTH
        val tooSmall = ListeningModePlacement.clampPanel(ListeningModePanel(0f, 0f, 0.01f), 0.1f, min, max)
        val tooLarge = ListeningModePlacement.clampPanel(ListeningModePanel(0f, 0f, 0.9f), 0.1f, min, max)

        assertEquals(min, tooSmall.width)
        assertEquals(max, tooLarge.width)
    }

    @Test
    fun `가운데 가까이 오면 그 축에서 가운데에 붙는다`() {
        val snap = ListeningModePlacement.snapToCenter(
            ListeningModePanel(x = 0.31f, y = 0.1f, width = 0.4f),
            heightFraction = 0.2f, thresholdX = 0.02f, thresholdY = 0.02f,
        )

        assertEquals(0.3f, snap.panel.x, 1e-6f)
        assertEquals(0.1f, snap.panel.y, 1e-6f)
        assertEquals(true, snap.isCenteredX)
        assertEquals(false, snap.isCenteredY)
    }

    @Test
    fun `세로 가운데에도 붙는다`() {
        val snap = ListeningModePlacement.snapToCenter(
            ListeningModePanel(x = 0f, y = 0.41f, width = 0.4f),
            heightFraction = 0.2f, thresholdX = 0.02f, thresholdY = 0.02f,
        )

        assertEquals(0.4f, snap.panel.y, 1e-6f)
        assertEquals(true, snap.isCenteredY)
    }

    @Test
    fun `가운데에서 멀면 그대로 둔다`() {
        val panel = ListeningModePanel(x = 0.1f, y = 0.1f, width = 0.4f)
        val snap = ListeningModePlacement.snapToCenter(panel, heightFraction = 0.2f, thresholdX = 0.02f, thresholdY = 0.02f)

        assertEquals(panel, snap.panel)
        assertEquals(false, snap.isCenteredX || snap.isCenteredY)
    }

    @Test
    fun `세로 화면에서는 좌우만 움직일 수 있다`() {
        val clamped = ListeningModePlacement.clampCover(ListeningModeCover(zoom = 1f, centerX = 0f, centerY = 0f), screenAspect = 0.5f, coverAspect = 1f)

        assertEquals(0.25f, clamped.centerX, 1e-6f)
        assertEquals(0.5f, clamped.centerY, 1e-6f)
    }
}
