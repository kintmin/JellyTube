package com.kintmin.presentation.ui.thumbnail_edit

import com.kintmin.presentation.ui.thumbnail_edit.palette.THUMBNAIL_RECENT_COLOR_COUNT
import com.kintmin.presentation.ui.thumbnail_edit.palette.withRecentColor
import org.junit.Assert.assertEquals
import org.junit.Test

class ThumbnailRecentColorsTest {

    private fun color(index: Int) = 0xFF000000.toInt() or index

    @Test
    fun `새 색은 맨 앞에 둔다`() {
        assertEquals(listOf(color(2), color(1)), listOf(color(1)).withRecentColor(color(2)))
    }

    @Test
    fun `이미 있던 색은 앞으로 옮기고 중복을 만들지 않는다`() {
        val recent = listOf(color(1), color(2), color(3))

        assertEquals(listOf(color(3), color(1), color(2)), recent.withRecentColor(color(3)))
    }

    @Test
    fun `맨 앞의 색을 다시 쓰면 그대로다`() {
        val recent = listOf(color(1), color(2))

        assertEquals(recent, recent.withRecentColor(color(1)))
    }

    @Test
    fun `넘치면 가장 오래된 것을 민다`() {
        val full = (1..THUMBNAIL_RECENT_COLOR_COUNT).map(::color)

        val next = full.withRecentColor(color(99))

        assertEquals(THUMBNAIL_RECENT_COLOR_COUNT, next.size)
        assertEquals(color(99), next.first())
        assertEquals(false, next.contains(color(THUMBNAIL_RECENT_COLOR_COUNT)))
    }

    @Test
    fun `알파가 달라도 같은 색은 한 칸이다`() {
        val translucent = 0x80123456.toInt()
        val opaque = 0xFF123456.toInt()

        assertEquals(listOf(opaque), listOf(opaque).withRecentColor(translucent))
    }
}
