package com.kintmin.presentation.extension

import com.kintmin.domain.audio_media.model.ImageFileFormat
import com.kintmin.domain.audio_media.model.ImageFileInfo
import org.junit.Assert.assertEquals
import org.junit.Test

class ImageFileInfoTextTest {

    @Test
    fun `해상도는 가로×세로다`() {
        assertEquals("1280×720", ImageFileInfo(1280, 720, ImageFileFormat.WEBP).resolutionText)
    }

    @Test
    fun `WebP 는 흔히 쓰는 대소문자로 적는다`() {
        assertEquals("WebP", ImageFileFormat.WEBP.displayName)
    }
}
