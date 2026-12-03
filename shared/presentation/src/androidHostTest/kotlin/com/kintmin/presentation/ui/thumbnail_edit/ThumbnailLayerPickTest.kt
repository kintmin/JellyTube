package com.kintmin.presentation.ui.thumbnail_edit

import com.kintmin.presentation.ui.thumbnail_edit.canvas.ThumbnailHandle
import com.kintmin.presentation.ui.thumbnail_edit.canvas.ThumbnailLayerPick
import com.kintmin.presentation.ui.thumbnail_edit.canvas.pickThumbnailLayer
import org.junit.Assert.assertEquals
import org.junit.Test

class ThumbnailLayerPickTest {

    @Test
    fun `핸들이 가장 먼저다`() {
        val pick = pickThumbnailLayer(
            selectedIndex = 0,
            handleUnderTouch = ThumbnailHandle.BottomRight,
            // 핸들은 사각형 밖에도 있어 다른 그림과 겹칠 수 있다
            topmostIndexAtPoint = 1,
            isInsideSelected = false,
        )

        assertEquals(ThumbnailLayerPick.Resize(ThumbnailHandle.BottomRight), pick)
    }

    @Test
    fun `고른 것 위에 겹친 그림을 누르면 그쪽이 골라진다`() {
        val pick = pickThumbnailLayer(
            selectedIndex = 0,
            handleUnderTouch = null,
            topmostIndexAtPoint = 1,
            // 고른 그림 안쪽이기도 하다 — 겹쳐 있으니 당연하다
            isInsideSelected = true,
        )

        assertEquals(ThumbnailLayerPick.Select(1), pick)
    }

    @Test
    fun `고른 것이 맨 앞이면 옮기기로 간다`() {
        val pick = pickThumbnailLayer(
            selectedIndex = 1,
            handleUnderTouch = null,
            topmostIndexAtPoint = 1,
            isInsideSelected = true,
        )

        assertEquals(ThumbnailLayerPick.MoveSelected, pick)
    }

    @Test
    fun `고른 것이 없어도 누른 자리의 그림을 고른다`() {
        val pick = pickThumbnailLayer(
            selectedIndex = null,
            handleUnderTouch = null,
            topmostIndexAtPoint = 2,
            isInsideSelected = false,
        )

        assertEquals(ThumbnailLayerPick.Select(2), pick)
    }

    @Test
    fun `그림이 없는 자리는 캔버스에 넘긴다`() {
        val pick = pickThumbnailLayer(
            selectedIndex = 0,
            handleUnderTouch = null,
            topmostIndexAtPoint = null,
            isInsideSelected = false,
        )

        assertEquals(ThumbnailLayerPick.None, pick)
    }

    @Test
    fun `고른 것의 틀 안이면 그 자리에 그림이 없어도 옮기기다`() {
        // 끄는 동안의 틀은 문서보다 앞서 있어 그림이 아직 없는 자리를 덮을 수 있다
        val pick = pickThumbnailLayer(
            selectedIndex = 0,
            handleUnderTouch = null,
            topmostIndexAtPoint = null,
            isInsideSelected = true,
        )

        assertEquals(ThumbnailLayerPick.MoveSelected, pick)
    }
}
