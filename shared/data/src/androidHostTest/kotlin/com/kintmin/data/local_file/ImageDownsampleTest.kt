package com.kintmin.data.local_file

import org.junit.Assert.assertEquals
import org.junit.Test

class ImageDownsampleTest {

    @Test
    fun `2047 이하는 줄이지 않는다`() {
        assertEquals(1, ImageDownsample.sampleSize(2047, 100))
        assertEquals(2047, ImageDownsample.targetLongSide(100, 2047))
    }

    @Test
    fun `2048 이상이면 2047 이하가 될 때까지 2배씩 줄인다`() {
        assertEquals(2, ImageDownsample.sampleSize(2048, 100))
        assertEquals(1024, ImageDownsample.targetLongSide(2048, 100))
        assertEquals(2, ImageDownsample.sampleSize(4095, 10))
        assertEquals(4, ImageDownsample.sampleSize(4096, 10))
        assertEquals(1024, ImageDownsample.targetLongSide(4096, 10))
    }

    @Test
    fun `긴 변은 가로와 세로 중 큰 쪽이다`() {
        assertEquals(ImageDownsample.sampleSize(5000, 300), ImageDownsample.sampleSize(300, 5000))
    }

    @Test
    fun `디코딩에 실패해 크기가 음수여도 줄이지 않는다`() {
        assertEquals(1, ImageDownsample.sampleSize(-1, -1))
    }

    @Test
    fun `기존 Android 루프와 같은 배율을 낸다`() {
        for (side in 1..20_000) {
            assertEquals("side=$side", legacySampleSize(side, 1), ImageDownsample.sampleSize(side, 1))
        }
    }

    private fun legacySampleSize(width: Int, height: Int): Int {
        var sampleSize = 1
        while (maxOf(width, height) / (sampleSize * 2) >= 1024) sampleSize *= 2
        return sampleSize
    }
}
