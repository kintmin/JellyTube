package com.kintmin.presentation.ui.thumbnail_edit

import com.kintmin.presentation.ui.thumbnail_edit.tool.ThumbnailTool
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ThumbnailEditToolClickTest {

    private fun state(tool: ThumbnailTool?, isToolPanelExpanded: Boolean) =
        ThumbnailEditUiState.getMock().copy(tool = tool, isToolPanelExpanded = isToolPanelExpanded)

    @Test
    fun `다른 도구를 누르면 패널을 펼친 채로 고른다`() {
        val next = state(tool = ThumbnailTool.Pen, isToolPanelExpanded = false).clickTool(ThumbnailTool.Erase)

        assertEquals(ThumbnailTool.Erase, next.tool)
        assertTrue(next.isToolPanelExpanded)
    }

    @Test
    fun `아무 도구도 없을 때 누르면 패널을 펼친 채로 고른다`() {
        val next = state(tool = null, isToolPanelExpanded = false).clickTool(ThumbnailTool.Layer)

        assertEquals(ThumbnailTool.Layer, next.tool)
        assertTrue(next.isToolPanelExpanded)
    }

    @Test
    fun `고른 도구의 접힌 패널은 다시 누르면 펼친다`() {
        ThumbnailTool.entries.filter { it.hasSettingsPanel }.forEach { tool ->
            val next = state(tool = tool, isToolPanelExpanded = false).clickTool(tool)

            assertEquals(tool, next.tool)
            assertTrue(next.isToolPanelExpanded)
        }
    }

    @Test
    fun `고른 도구의 펼친 패널은 다시 누르면 도구를 둔 채 접는다`() {
        ThumbnailTool.entries.filter { it.hasSettingsPanel }.forEach { tool ->
            val next = state(tool = tool, isToolPanelExpanded = true).clickTool(tool)

            assertEquals(tool, next.tool)
            assertFalse(next.isToolPanelExpanded)
        }
    }

    @Test
    fun `패널이 없는 자르기는 다시 눌러도 풀리지 않는다`() {
        val next = state(tool = ThumbnailTool.Crop, isToolPanelExpanded = false).clickTool(ThumbnailTool.Crop)

        assertEquals(ThumbnailTool.Crop, next.tool)
    }

    @Test
    fun `이동을 누르면 도구를 푼다`() {
        val next = state(tool = ThumbnailTool.Pen, isToolPanelExpanded = true).clickMove()

        assertNull(next.tool)
    }
}
