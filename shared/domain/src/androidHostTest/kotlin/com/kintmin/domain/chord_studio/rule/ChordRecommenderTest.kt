package com.kintmin.domain.chord_studio.rule

import com.kintmin.domain.chord_studio.model.ChordEra
import com.kintmin.domain.chord_studio.model.ChordEvidence
import com.kintmin.domain.chord_studio.model.ChordFeeling
import com.kintmin.domain.chord_studio.model.ChordGenre
import com.kintmin.domain.chord_studio.model.ChordPattern
import com.kintmin.domain.chord_studio.model.ChordSubstitution
import com.kintmin.domain.chord_studio.model.ChordVoicing
import com.kintmin.domain.chord_studio.model.ScaleChange
import com.kintmin.musictheory.ChordKind
import com.kintmin.musictheory.ChordMove
import com.kintmin.musictheory.Scale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ChordRecommenderTest {

    @Test
    fun `어느 느낌을 골라도 그 느낌이 대표인 화음을 먼저 권한다`() {
        ChordFeeling.entries.forEach { feeling ->
            val isMain = recommendChords(feeling, style = null).map { it.impression.feelings.first() == feeling }

            assertTrue("$feeling", isMain.first())
            assertEquals("$feeling", isMain.sortedDescending(), isMain)
        }
    }

    @Test
    fun `느낌과 시대나 장르에 모두 맞는 화음만 권하고 모자라도 다른 것으로 채우지 않는다`() {
        ChordFeeling.entries.forEach { feeling ->
            (ChordEra.entries + ChordGenre.entries).forEach { style ->
                recommendChords(feeling, style).forEach { chord ->
                    assertTrue("$feeling $style $chord", feeling in chord.impression.feelings)
                    assertTrue("$feeling $style $chord", style in chord.styles)
                }
            }
        }
    }

    @Test
    fun `가리지 않으면 모든 화음이 나온다`() {
        assertEquals(ChordKind.entries, recommendChords(feeling = null, style = null))
    }

    @Test
    fun `느낌을 처음 들려주는 화음은 그 느낌이 대표다`() {
        ChordFeeling.entries.forEach { assertEquals(it, it.representative.impression.feelings.first()) }
    }

    @Test
    fun `시대는 쓰여 온 방식만으로는 붙이지 않는다`() {
        val techniques = ChordVoicing.entries + ChordPattern.entries + Scale.entries.map(::ScaleChange) + ChordSubstitution.entries
        val allStyles = ChordKind.entries.map { it to it.styles } +
            ChordMove.entries.map { it to it.styles.orEmpty() } +
            techniques.map { it to it.styles }

        allStyles.forEach { (subject, styles) ->
            styles.filterKeys { it is ChordEra }.forEach { (era, evidence) ->
                assertTrue("$subject $era", evidence == ChordEvidence.STATISTICS || evidence == ChordEvidence.LITERATURE)
            }
        }
    }
}
