package com.kintmin.presentation.ui.thumbnail_edit

import com.kintmin.presentation.ui.thumbnail_edit.tool.ThumbnailColorTarget
import com.kintmin.presentation.ui.thumbnail_edit.tool.ThumbnailTool
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ThumbnailEditColorStateTest {

    private val state = ThumbnailEditUiState.getMock().copy(tool = ThumbnailTool.Pen, isToolPanelExpanded = true)

    @Test
    fun `캔버스를 만지면 패널이 접힌다`() {
        assertFalse(state.touchCanvas().isToolPanelExpanded)
    }

    @Test
    fun `스포이드 중에는 캔버스를 만져도 패널이 접히지 않는다`() {
        val picking = state.toggleEyedropper(ThumbnailColorTarget.Pen)

        assertTrue(picking.touchCanvas().isToolPanelExpanded)
    }

    @Test
    fun `같은 스포이드를 다시 누르면 풀린다`() {
        val armed = state.toggleEyedropper(ThumbnailColorTarget.Pen)

        assertEquals(ThumbnailColorTarget.Pen, armed.colorPickTarget)
        assertNull(armed.toggleEyedropper(ThumbnailColorTarget.Pen).colorPickTarget)
    }

    @Test
    fun `다른 곳의 스포이드를 누르면 그쪽으로 옮겨 간다`() {
        val armed = state.toggleEyedropper(ThumbnailColorTarget.Pen)

        assertEquals(
            ThumbnailColorTarget.Background,
            armed.toggleEyedropper(ThumbnailColorTarget.Background).colorPickTarget,
        )
    }

    @Test
    fun `도구를 바꾸면 스포이드가 풀린다`() {
        val armed = state.toggleEyedropper(ThumbnailColorTarget.Pen)

        assertNull(armed.clickTool(ThumbnailTool.Layer).colorPickTarget)
        assertNull(armed.clickTool(ThumbnailTool.Pen).colorPickTarget)
    }

    @Test
    fun `바탕을 고르면 그림 레이어는 풀리고 그 반대도 그렇다`() {
        val layer = state.selectLayer(2)
        val background = layer.selectBackground()

        assertEquals(2, layer.selectedLayerIndex)
        assertFalse(layer.isBackgroundSelected)
        assertNull(background.selectedLayerIndex)
        assertTrue(background.isBackgroundSelected)
        assertFalse(background.selectLayer(1).isBackgroundSelected)
        assertEquals(1, background.selectLayer(1).selectedLayerIndex)
    }

    @Test
    fun `레이어나 바탕을 고르면 집던 색이 갈 곳이 사라진다`() {
        val armed = state.toggleEyedropper(ThumbnailColorTarget.Background)

        assertNull(armed.selectLayer(0).colorPickTarget)
        assertNull(armed.selectBackground().colorPickTarget)
    }

    @Test
    fun `쓴 색은 앞에서부터 쌓이고 같은 색은 앞으로 온다`() {
        val next = state.withRecentColor(0xFF111111.toInt())
            .withRecentColor(0xFF222222.toInt())
            .withRecentColor(0xFF111111.toInt())

        assertEquals(listOf(0xFF111111.toInt(), 0xFF222222.toInt()), next.recentColors)
    }

    @Test
    fun `펼친 패널이 팔레트일 때만 팔레트로 친다`() {
        val penPalette = state.copy(isPenPaletteOpen = true)
        val layerBackground = state.copy(tool = ThumbnailTool.Layer).selectBackground()

        assertTrue(penPalette.isPaletteShown)
        assertFalse(penPalette.copy(isToolPanelExpanded = false).isPaletteShown)
        assertFalse(state.isPaletteShown)
        assertTrue(layerBackground.isPaletteShown)
        assertFalse(layerBackground.copy(tool = ThumbnailTool.Pen).isPaletteShown)
    }
}
