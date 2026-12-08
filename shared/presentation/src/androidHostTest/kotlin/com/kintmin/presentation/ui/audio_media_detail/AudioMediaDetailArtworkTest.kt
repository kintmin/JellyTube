package com.kintmin.presentation.ui.audio_media_detail

import org.junit.Assert.assertEquals
import org.junit.Test

class AudioMediaDetailArtworkTest {

    @Test
    fun `가로로 긴 사진은 가리지 않는다`() {
        assertEquals(0, initialArtworkHiddenHeight(widthPx = 1080, aspectRatio = 16f / 9f))
    }

    @Test
    fun `정사각형 사진은 가리지 않는다`() {
        assertEquals(0, initialArtworkHiddenHeight(widthPx = 1080, aspectRatio = 1f))
    }

    @Test
    fun `세로로 긴 사진은 1대1 높이를 넘는 만큼 가린다`() {
        assertEquals(1920 - 1080, initialArtworkHiddenHeight(widthPx = 1080, aspectRatio = 9f / 16f))
    }
}
