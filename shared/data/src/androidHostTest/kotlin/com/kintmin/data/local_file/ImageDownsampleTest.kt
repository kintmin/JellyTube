package com.kintmin.data.local_file

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ImageDownsampleTest {

    @Test
    fun `큰 이미지는 긴 변이 줄이지 않는 가장 큰 크기 안에 들 때까지 2배씩 줄인다`() {
        val sides = 1..20_000
        val limit = sides.last { ImageDownsample.sampleSize(it, 1) == 1 }
        assertTrue("limit=$limit", limit < sides.last)

        for (side in sides) {
            val sampleSize = ImageDownsample.sampleSize(side, 1)
            assertTrue("side=$side", sampleSize and (sampleSize - 1) == 0)
            assertTrue("side=$side", side / sampleSize <= limit)
            if (sampleSize > 1) assertTrue("side=$side", side / (sampleSize / 2) > limit)
        }
    }

    @Test
    fun `가로와 세로 중 긴 쪽을 기준으로 줄인다`() {
        for (side in 1..20_000 step 7) {
            assertEquals("side=$side", ImageDownsample.sampleSize(side, 1), ImageDownsample.sampleSize(1, side))
        }
    }

    @Test
    fun `iOS 가 쓰는 목표 긴 변은 Android 의 배율로 줄인 크기와 같다`() {
        for (side in 1..20_000 step 7) {
            val sampleSize = ImageDownsample.sampleSize(side, 1)
            listOf(ImageDownsample.targetLongSide(side, 1), ImageDownsample.targetLongSide(1, side)).forEach { target ->
                assertTrue("side=$side target=$target", target * sampleSize in side until side + sampleSize)
            }
        }
    }

    @Test
    fun `디코딩에 실패해 크기가 음수여도 줄이지 않는다`() {
        assertEquals(1, ImageDownsample.sampleSize(-1, -1))
    }
}
