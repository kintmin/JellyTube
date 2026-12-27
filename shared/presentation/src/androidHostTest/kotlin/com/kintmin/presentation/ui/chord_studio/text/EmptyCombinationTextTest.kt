package com.kintmin.presentation.ui.chord_studio.text

import com.kintmin.domain.chord_studio.model.ChordEra
import com.kintmin.domain.chord_studio.model.ChordFeeling
import com.kintmin.domain.chord_studio.model.ChordGenre
import com.kintmin.domain.chord_studio.model.ChordStyle
import com.kintmin.domain.chord_studio.rule.recommendChords
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EmptyCombinationTextTest {

    private val styles: List<ChordStyle> = ChordEra.entries + ChordGenre.entries
    private val combinations = ChordFeeling.entries.flatMap { feeling -> styles.map { feeling to it } }

    @Test
    fun `맞는 화음이 없는 조합에만 그 이유가 있다`() {
        combinations.forEach { (feeling, style) ->
            val isEmpty = recommendChords(feeling, style).isEmpty()

            assertEquals("$feeling $style", isEmpty, emptyCombinationOf(feeling, style) != null)
        }
    }

    @Test
    fun `대신 가 보라고 하는 시대나 장르에는 그 느낌의 화음이 있다`() {
        combinations.forEach { (feeling, style) ->
            val elsewhere = emptyCombinationOf(feeling, style)?.elsewhere ?: return@forEach

            assertTrue("$feeling $style", recommendChords(feeling, elsewhere).isNotEmpty())
        }
    }
}
