package com.kintmin.domain.chord_studio.rule

import com.kintmin.domain.chord_studio.model.ChordEra
import com.kintmin.domain.chord_studio.model.ChordFeeling
import com.kintmin.musictheory.ChordKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ChordRecommenderTest {

    @Test
    fun `어느 느낌을 골라도 그 느낌이 대표인 화음을 먼저 권한다`() {
        ChordFeeling.entries.forEach { feeling ->
            val isMain = recommendChords(feeling, era = null).chords.map { it.impression.feelings.first() == feeling }

            assertTrue("$feeling", isMain.first())
            assertEquals("$feeling", isMain.sortedDescending(), isMain)
        }
    }

    @Test
    fun `느낌과 시대에 모두 맞는 화음을 권하고 없을 때만 시대를 뺀다`() {
        ChordFeeling.entries.forEach { feeling ->
            ChordEra.entries.forEach { era ->
                val recommendation = recommendChords(feeling, era)

                assertTrue("$feeling $era", recommendation.chords.isNotEmpty())
                recommendation.chords.forEach { chord ->
                    assertTrue("$feeling $era $chord", feeling in chord.impression.feelings)
                    assertEquals("$feeling $era $chord", recommendation.isEraIgnored, era !in chord.impression.eras)
                }
            }
        }
    }

    @Test
    fun `가리지 않으면 모든 화음이 나온다`() {
        assertEquals(ChordKind.entries, recommendChords(feeling = null, era = null).chords)
    }
}
