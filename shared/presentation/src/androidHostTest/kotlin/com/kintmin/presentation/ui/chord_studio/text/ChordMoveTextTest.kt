package com.kintmin.presentation.ui.chord_studio.text

import com.kintmin.domain.chord_studio.model.SoundDirection
import com.kintmin.domain.chord_studio.rule.leaning
import com.kintmin.musictheory.ChordMove
import org.junit.Assert.assertEquals
import org.junit.Test

class ChordMoveTextTest {

    @Test
    fun `이름이 내려앉는다고 말하는 길은 위로 이을 때 앞에 권하지 않는다`() {
        val sinking = ChordMove.entries.filter { move -> listOf("내려", "가라앉").any { it in move.text.name } }

        assertEquals(emptyList<ChordMove>(), sinking.filter { it.leaning != SoundDirection.DOWN })
    }
}
