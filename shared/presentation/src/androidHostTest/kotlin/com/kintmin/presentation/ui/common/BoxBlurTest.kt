package com.kintmin.presentation.ui.common

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BoxBlurTest {

    @Test
    fun `반경이 0 이면 그대로다`() {
        val pixels = intArrayOf(0xFF102030.toInt(), 0xFF405060.toInt(), 0xFF708090.toInt(), 0xFFA0B0C0.toInt())
        assertArrayEquals(pixels, boxBlur(pixels, 2, 2, radius = 0))
    }

    @Test
    fun `한 색으로 칠한 그림은 흐려도 같은 색이다`() {
        val color = 0xFF336699.toInt()
        val blurred = boxBlur(IntArray(8 * 5) { color }, 8, 5, radius = 3)
        assertTrue(blurred.all { it == color })
    }

    @Test
    fun `밝은 점 하나는 사방으로 같게 번지고 가운데가 가장 밝다`() {
        val size = 9
        val center = size / 2
        val pixels = IntArray(size * size) { 0xFF000000.toInt() }
        pixels[center * size + center] = 0xFFFFFFFF.toInt()

        val blurred = boxBlur(pixels, size, size, radius = 1)
        fun red(x: Int, y: Int) = (blurred[y * size + x] ushr 16) and 0xFF

        assertEquals(red(center - 2, center), red(center + 2, center))
        assertEquals(red(center, center - 2), red(center, center + 2))
        assertEquals(red(center - 2, center), red(center, center - 2))
        assertTrue(red(center, center) > red(center + 1, center))
        assertTrue(red(center + 1, center) > red(center + 2, center))
        assertTrue(red(center + 2, center) > 0)
    }

    @Test
    fun `채널은 서로 섞이지 않는다`() {
        val pixels = IntArray(6 * 6) { if (it % 2 == 0) 0xFFFF0000.toInt() else 0xFF0000FF.toInt() }
        val blurred = boxBlur(pixels, 6, 6, radius = 2)
        assertTrue(blurred.all { (it ushr 24) == 0xFF && (it ushr 8 and 0xFF) == 0 })
    }

    @Test
    fun `premultiply 를 되돌리면 불투명한 색은 그대로다`() {
        val pixels = intArrayOf(0xFF336699.toInt(), 0xFF000000.toInt(), 0xFFFFFFFF.toInt())
        assertArrayEquals(pixels, unpremultiplyArgb(premultiplyArgb(pixels)))
    }

    @Test
    fun `투명한 픽셀의 색은 흐림에 번지지 않는다`() {
        val pixels = IntArray(6 * 6) { if (it % 6 < 3) 0xFFFFFFFF.toInt() else 0x00000000 }
        val blurred = unpremultiplyArgb(boxBlur(premultiplyArgb(pixels), 6, 6, radius = 2))
        assertTrue(blurred.filter { (it ushr 24) != 0 }.all { (it and 0xFFFFFF) == 0xFFFFFF })
    }
}
