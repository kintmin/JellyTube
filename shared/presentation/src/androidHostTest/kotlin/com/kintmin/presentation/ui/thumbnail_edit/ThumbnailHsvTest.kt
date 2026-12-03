package com.kintmin.presentation.ui.thumbnail_edit

import com.kintmin.presentation.ui.thumbnail_edit.palette.ThumbnailHsv
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test

class ThumbnailHsvTest {

    private fun argb(red: Int, green: Int, blue: Int) =
        0xFF000000.toInt() or (red shl 16) or (green shl 8) or blue

    @Test
    fun `RGB 를 HSV 로 바꿨다가 되돌리면 같은 색이다`() {
        for (red in 0..255 step 5) {
            for (green in 0..255 step 5) {
                for (blue in 0..255 step 5) {
                    val color = argb(red, green, blue)
                    assertEquals(color, ThumbnailHsv.fromArgb(color).toArgb())
                }
            }
        }
    }

    @Test
    fun `기본색의 색조는 알려진 값이다`() {
        assertEquals(0f, ThumbnailHsv.fromArgb(argb(255, 0, 0)).hue, 0.01f)
        assertEquals(120f, ThumbnailHsv.fromArgb(argb(0, 255, 0)).hue, 0.01f)
        assertEquals(240f, ThumbnailHsv.fromArgb(argb(0, 0, 255)).hue, 0.01f)
        assertEquals(argb(255, 255, 0), ThumbnailHsv(hue = 60f, saturation = 1f, value = 1f).toArgb())
    }

    @Test
    fun `색조 360 은 빨강이다`() {
        assertEquals(argb(255, 0, 0), ThumbnailHsv(hue = 360f, saturation = 1f, value = 1f).toArgb())
    }

    @Test
    fun `명도가 0 이어도 같은 색이면 색조를 지킨다`() {
        val picked = ThumbnailHsv(hue = 200f, saturation = 0.5f, value = 0f)

        assertSame(picked, picked.syncedWith(argb(0, 0, 0)))
    }

    @Test
    fun `채도가 0 이어도 같은 색이면 색조를 지킨다`() {
        val picked = ThumbnailHsv(hue = 200f, saturation = 0f, value = 0.5f)

        assertSame(picked, picked.syncedWith(picked.toArgb()))
    }

    @Test
    fun `밖에서 다른 색이 오면 새로 계산한다`() {
        val picked = ThumbnailHsv(hue = 200f, saturation = 0.5f, value = 0.5f)
        val synced = picked.syncedWith(argb(255, 0, 0))

        assertEquals(argb(255, 0, 0), synced.toArgb())
        assertEquals(0f, synced.hue, 0.01f)
    }
}
