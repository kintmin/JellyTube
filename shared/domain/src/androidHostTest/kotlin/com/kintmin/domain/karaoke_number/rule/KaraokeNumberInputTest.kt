package com.kintmin.domain.karaoke_number.rule

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class KaraokeNumberInputTest {

    @Test
    fun `앞뒤 공백은 덜어내고 번호를 받는다`() {
        assertEquals("98765", KaraokeNumberInput.normalize(" 98765 "))
    }

    @Test
    fun `숫자가 아닌 글자가 섞이면 받지 않는다`() {
        assertNull(KaraokeNumberInput.normalize("98-765"))
        assertNull(KaraokeNumberInput.normalize("９８７"))
    }

    @Test
    fun `비어 있으면 받지 않는다`() {
        assertNull(KaraokeNumberInput.normalize("   "))
    }

    @Test
    fun `최대 길이를 넘으면 받지 않는다`() {
        assertNull(KaraokeNumberInput.normalize("1".repeat(KaraokeNumberInput.MAX_LENGTH + 1)))
    }
}
