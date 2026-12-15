package com.kintmin.presentation.ui.common

import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FittedArtworkHeightTest {

    private val width = 400.dp
    private val tallWindow = 900.dp

    @Test
    fun `가로 화면처럼 16대9 조차 들어가지 않으면 위 한도가 이긴다`() {
        assertEquals(162.dp, fittedArtworkHeight(800.dp, windowHeight = 360.dp, aspectRatio = 16f / 9f))
    }

    @Test
    fun `1px 미만의 반올림 차이는 빈자리로 보지 않는다`() {
        assertFalse(leavesGap(1080, 607, aspectRatio = 16f / 9f))
    }

    @Test
    fun `비율이 다르거나 모르면 빈자리가 있다`() {
        assertTrue(leavesGap(1280, 720, aspectRatio = 1f))
        assertTrue(leavesGap(1280, 720, aspectRatio = null))
    }
}
