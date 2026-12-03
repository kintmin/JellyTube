package com.kintmin.presentation.ui.thumbnail_edit

import com.kintmin.presentation.ui.thumbnail_edit.palette.filterChannelText
import com.kintmin.presentation.ui.thumbnail_edit.palette.filterHexText
import com.kintmin.presentation.ui.thumbnail_edit.palette.hexOf
import com.kintmin.presentation.ui.thumbnail_edit.palette.parseChannel
import com.kintmin.presentation.ui.thumbnail_edit.palette.parseHex
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ThumbnailColorInputTest {

    @Test
    fun `채널 칸은 숫자만 세 자리까지 받는다`() {
        assertEquals("12", filterChannelText("1a2"))
        assertEquals("123", filterChannelText("12345"))
        assertEquals("", filterChannelText("-.,"))
    }

    @Test
    fun `255 를 넘는 값은 255 로 자른다`() {
        assertEquals(255, parseChannel("256"))
        assertEquals(255, parseChannel("999"))
        assertEquals(0, parseChannel("0"))
        assertEquals(7, parseChannel("007"))
    }

    @Test
    fun `빈 칸은 확정하지 않는다`() {
        assertNull(parseChannel(""))
    }

    @Test
    fun `HEX 칸은 16진수만 대문자로 여섯 자리까지 받고 샵은 걸러진다`() {
        assertEquals("A1B2C3", filterHexText("#a1b2c3"))
        assertEquals("A1B2C3", filterHexText("a1b2c3dd"))
        assertEquals("1A", filterHexText("1gA"))
    }

    @Test
    fun `HEX 는 여섯 자리가 찼을 때만 불투명한 색이 된다`() {
        assertEquals(0xFFA1B2C3.toInt(), parseHex("A1B2C3"))
        assertNull(parseHex("A1B2C"))
        assertNull(parseHex(""))
    }

    @Test
    fun `HEX 표기는 여섯 자리 대문자이고 알파를 담지 않는다`() {
        assertEquals("A1B2C3", hexOf(0xFFA1B2C3.toInt()))
        assertEquals("00000F", hexOf(0xFF00000F.toInt()))
    }
}
