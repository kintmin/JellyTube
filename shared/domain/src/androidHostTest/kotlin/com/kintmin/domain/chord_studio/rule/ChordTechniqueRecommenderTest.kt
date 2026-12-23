package com.kintmin.domain.chord_studio.rule

import com.kintmin.domain.chord_studio.model.ChordChange
import com.kintmin.domain.chord_studio.model.ChordEra
import com.kintmin.domain.chord_studio.model.ChordGenre
import com.kintmin.domain.chord_studio.model.ChordPattern
import com.kintmin.domain.chord_studio.model.ChordProgression
import com.kintmin.domain.chord_studio.model.ChordStyle
import com.kintmin.domain.chord_studio.model.ChordSubstitution
import com.kintmin.domain.chord_studio.model.ScaleChange
import com.kintmin.musictheory.ChordKind
import com.kintmin.musictheory.PitchLetter
import com.kintmin.musictheory.PitchName
import com.kintmin.musictheory.Scale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ChordTechniqueRecommenderTest {

    private val single = ChordProgression(ChordKind.MAJOR)

    @Test
    fun `화음을 바꿔도 음이 그대로인 방법은 권하지 않는다`() {
        assertTrue(ScaleChange(Scale.IONIAN) !in recommendTechniques(single))
        POSSIBLE_PROGRESSIONS.zip(POSSIBLE_VOICES).forEach { (progression, voices) ->
            recommendTechniques(progression).filterIsInstance<ChordChange>().forEach { change ->
                assertTrue("$progression $change", voices.changedBy(change).chords.map { it.full } != voices.chords.map { it.full })
            }
        }
    }

    @Test
    fun `다음 화음으로 다가가는 방법은 화음이 둘 이상일 때만 권한다`() {
        val needingNext = setOf(
            ChordSubstitution.SECONDARY_DOMINANT, ChordSubstitution.TRITONE_SUBSTITUTE, ChordSubstitution.CHROMATIC_SLIDE,
        )

        assertTrue(recommendTechniques(single).none { it in needingNext })
        assertTrue(recommendTechniques(single + recommendNextChords(single).first()).containsAll(needingNext))
    }

    @Test
    fun `치는 방식은 어떤 화음에나 모두 권한다`() = POSSIBLE_PROGRESSIONS.forEach { progression ->
        assertEquals(ChordPattern.entries - ChordPattern.BLOCK, recommendTechniques(progression).filterIsInstance<ChordPattern>())
    }

    @Test
    fun `시대와 장르의 예제는 그 시대나 장르의 방법으로만 치고 도에서 시작한 것으로 담는다`() {
        val styles: List<ChordStyle> = ChordEra.entries + ChordGenre.entries
        styles.forEach { style ->
            val (progression, variation) = style.example

            assertTrue("$style", variation.techniques.isNotEmpty() && variation.techniques.all { style in it.styles })
            assertEquals("$style", PitchName(PitchLetter.C), progression.links.first().chord.root)
        }
    }
}
