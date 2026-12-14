package com.kintmin.data.local_file

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ImageDownsampleTest {

    @Test
    fun `2배씩 줄이고 한 단계 덜 줄이면 줄이지 않는 가장 큰 크기를 넘는다`() {
        val sides = 1..20_000
        val limit = sides.last { ImageDownsample.sampleSize(it, 1) == 1 }

        for (side in sides) {
            val sampleSize = ImageDownsample.sampleSize(side, 1)
            assertTrue("side=$side", sampleSize and (sampleSize - 1) == 0)
            if (sampleSize > 1) assertTrue("side=$side", side / (sampleSize / 2) > limit)
        }
    }

    @Test
    fun `긴 변은 가로와 세로 중 큰 쪽이다`() {
        assertEquals(ImageDownsample.sampleSize(5000, 300), ImageDownsample.sampleSize(300, 5000))
    }

    @Test
    fun `디코딩에 실패해 크기가 음수여도 줄이지 않는다`() {
        assertEquals(1, ImageDownsample.sampleSize(-1, -1))
    }
}
