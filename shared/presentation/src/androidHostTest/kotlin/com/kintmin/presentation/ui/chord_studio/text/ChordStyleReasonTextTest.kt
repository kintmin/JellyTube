package com.kintmin.presentation.ui.chord_studio.text

import com.kintmin.domain.chord_studio.rule.styles
import com.kintmin.musictheory.ChordKind
import org.junit.Assert.assertEquals
import org.junit.Test

class ChordStyleReasonTextTest {

    @Test
    fun `화음에 붙인 시대와 장르마다 이유가 있다`() {
        ChordKind.entries.forEach { assertEquals("$it", it.styles.keys, it.styleReasons.keys) }
    }
}
