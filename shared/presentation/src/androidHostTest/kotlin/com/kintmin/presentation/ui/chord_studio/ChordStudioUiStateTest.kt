package com.kintmin.presentation.ui.chord_studio

import com.kintmin.domain.chord_studio.model.ChordEra
import com.kintmin.domain.chord_studio.model.ChordFeeling
import com.kintmin.domain.chord_studio.model.ChordGenre
import com.kintmin.domain.chord_studio.model.ChordProgression
import com.kintmin.domain.chord_studio.rule.impression
import com.kintmin.musictheory.ChordKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ChordStudioUiStateTest {

    private val dream = ChordStudioUiState(progression = ChordProgression(ChordKind.DREAM))

    @Test
    fun `고른 느낌은 첫 화음을 고른 뒤에도 이을 화음에 이어진다`() {
        val nexts = dream.copy(feeling = ChordFeeling.SCARY).nextChords.matching

        assertTrue(nexts.isNotEmpty())
        assertTrue(nexts.all { ChordFeeling.SCARY in it.impression.feelings })
    }

    @Test
    fun `느낌을 고르지 않아도 드림 코드 다음에는 그 느낌의 화음을 먼저 권한다`() {
        val nexts = dream.nextChords.matching

        assertTrue(nexts.isNotEmpty())
        assertTrue(nexts.all { ChordKind.DREAM.impression.feelings.first() in it.impression.feelings })
    }

    @Test
    fun `느낌이나 시대, 장르마다 보이는 수는 그것을 골랐을 때 이어 갈 화음 수와 같다`() {
        ChordFeeling.entries.forEach { feeling ->
            assertEquals("$feeling", dream.copy(feeling = feeling).nextChords.matching.size, dream.nextChordCount(feeling = feeling))
        }
        (ChordEra.entries + ChordGenre.entries).forEach { style ->
            assertEquals("$style", dream.copy(style = style).nextChords.matching.size, dream.nextChordCount(style = style))
        }
    }
}
