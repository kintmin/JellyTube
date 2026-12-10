package com.kintmin.presentation.ui.thumbnail_edit

import com.kintmin.presentation.ui.thumbnail_edit.tool.ThumbnailTool
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ThumbnailEditStylusTest {

    private val initial = ThumbnailEditUiState.getMock()

    @Test
    fun `펜이 닿기 전에는 펜 전용이 꺼져 있고 스위치도 없다`() {
        assertFalse(initial.isStylusDetected)
        assertFalse(initial.isStylusOnly)
    }

    @Test
    fun `펜이 처음 닿으면 펜 전용을 켠다`() {
        val detected = initial.detectStylus()

        assertTrue(detected.isStylusDetected)
        assertTrue(detected.isStylusOnly)
    }

    @Test
    fun `사용자가 끈 펜 전용은 다음 펜 입력이 다시 켜지 않는다`() {
        val turnedOff = initial.detectStylus().toggleStylusOnly()

        assertFalse(turnedOff.detectStylus().isStylusOnly)
    }

    @Test
    fun `펜 전용이면 펜과 지우개에서만 손가락이 캔버스를 민다`() {
        val stylusOnly = initial.detectStylus()

        assertTrue(stylusOnly.copy(tool = ThumbnailTool.Pen).isFingerPanOnly)
        assertTrue(stylusOnly.copy(tool = ThumbnailTool.Erase).isFingerPanOnly)
        assertFalse(stylusOnly.copy(tool = ThumbnailTool.Crop).isFingerPanOnly)
        assertFalse(stylusOnly.copy(tool = ThumbnailTool.Layer).isFingerPanOnly)
        assertFalse(stylusOnly.copy(tool = null).isFingerPanOnly)
    }

    @Test
    fun `펜 전용을 끄면 손가락이 다시 긋는다`() {
        val off = initial.detectStylus().toggleStylusOnly().copy(tool = ThumbnailTool.Pen)

        assertFalse(off.isFingerPanOnly)
    }
}
