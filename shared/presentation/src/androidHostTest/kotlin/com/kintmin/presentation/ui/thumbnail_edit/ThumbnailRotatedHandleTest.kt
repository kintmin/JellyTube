package com.kintmin.presentation.ui.thumbnail_edit

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import com.kintmin.presentation.ui.thumbnail_edit.canvas.ThumbnailHandle
import com.kintmin.presentation.ui.thumbnail_edit.canvas.handleAt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ThumbnailRotatedHandleTest {

    // 가운데 (50, 25). 오른쪽 위 모서리 (100, 0) 는 90° 돌리면 (75, 75) 에 그려진다.
    private val frame = Rect(left = 0f, top = 0f, right = 100f, bottom = 50f)

    @Test
    fun `돌려서 그려진 핸들은 그려진 자리에서 집힌다`() {
        assertEquals(
            ThumbnailHandle.TopRight,
            frame.handleAt(position = Offset(75f, 75f), radius = 1f, rotationDeg = 90f),
        )
    }

    @Test
    fun `돌리기 전 자리에는 핸들이 없다`() {
        assertNull(frame.handleAt(position = Offset(100f, 0f), radius = 1f, rotationDeg = 90f))
    }

    @Test
    fun `돌리지 않았으면 기존과 같다`() {
        assertEquals(
            ThumbnailHandle.TopRight,
            frame.handleAt(position = Offset(100f, 0f), radius = 1f, rotationDeg = 0f),
        )
    }
}
