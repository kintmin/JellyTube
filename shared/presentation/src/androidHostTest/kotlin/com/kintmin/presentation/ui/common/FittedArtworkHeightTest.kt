package com.kintmin.presentation.ui.common

import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Test

class FittedArtworkHeightTest {

    private val width = 400.dp
    private val tallWindow = 900.dp

    @Test
    fun `비율을 모르면 16대9 다`() {
        assertEquals(225.dp, fittedArtworkHeight(width, tallWindow, aspectRatio = null))
    }

    @Test
    fun `한도 안의 비율은 그대로 따른다`() {
        assertEquals(300.dp, fittedArtworkHeight(width, tallWindow, aspectRatio = 4f / 3f))
    }

    @Test
    fun `16대9 보다 납작해도 칸은 16대9 아래로 줄지 않는다`() {
        assertEquals(225.dp, fittedArtworkHeight(width, tallWindow, aspectRatio = 3f))
    }

    @Test
    fun `세로로 긴 그림도 정사각형 높이에서 멈춘다`() {
        assertEquals(400.dp, fittedArtworkHeight(width, tallWindow, aspectRatio = 9f / 16f))
    }

    @Test
    fun `창이 낮으면 창 높이의 45퍼센트에서 멈춘다`() {
        assertEquals(315.dp, fittedArtworkHeight(width, windowHeight = 700.dp, aspectRatio = 1f))
    }

    @Test
    fun `가로 화면처럼 16대9 조차 들어가지 않으면 위 한도가 이긴다`() {
        assertEquals(162.dp, fittedArtworkHeight(800.dp, windowHeight = 360.dp, aspectRatio = 16f / 9f))
    }
}
