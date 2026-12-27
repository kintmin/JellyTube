package com.kintmin.domain.chord_studio.rule

import com.kintmin.domain.chord_studio.model.ChordEra
import com.kintmin.domain.chord_studio.model.ChordGenre
import com.kintmin.domain.chord_studio.model.ChordPattern
import com.kintmin.domain.chord_studio.model.ChordProgression
import com.kintmin.domain.chord_studio.model.ChordSample
import com.kintmin.domain.chord_studio.model.ChordStyle
import com.kintmin.domain.chord_studio.model.ChordSubstitution
import com.kintmin.domain.chord_studio.model.ChordVariation
import com.kintmin.domain.chord_studio.model.ScaleChange
import com.kintmin.domain.melody_studio.model.MelodyInstrument
import com.kintmin.domain.melody_studio.model.MelodyNote
import com.kintmin.domain.melody_studio.model.MelodyNoteLayer
import com.kintmin.musictheory.ChordKind
import com.kintmin.musictheory.Scale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ChordTechniqueRecommenderTest {

    private val single = ChordProgression(ChordKind.MAJOR)

    @Test
    fun `화음을 바꾸거나 달리 놓아도 소리가 그대로인 방법은 권하지 않는다`() {
        assertTrue(ScaleChange(Scale.IONIAN) !in recommendTechniques(single, placement = null))
        listOf(null, songAbove(64).atStart()).forEach { placement ->
            POSSIBLE_PROGRESSIONS.forEach { progression ->
                fun heardIn(variation: ChordVariation): Set<MelodyNote> {
                    val sample = ChordSample.Varied(progression, variation)
                    val chords = performChords(sample, ChordPattern.BLOCK, MelodyInstrument.LEAD, placement = placement)
                    return chords.score.layers.flatMap { (it as MelodyNoteLayer).notes }.toSet()
                }

                val original = heardIn(ChordVariation())

                recommendTechniques(progression, placement).filter { it !is ChordPattern }.forEach { technique ->
                    assertTrue("$progression $technique", heardIn(ChordVariation() + technique) != original)
                }
            }
        }
    }

    @Test
    fun `다음 화음으로 다가가는 방법은 화음이 둘 이상일 때만 권한다`() {
        val needingNext = setOf(
            ChordSubstitution.SECONDARY_DOMINANT, ChordSubstitution.TRITONE_SUBSTITUTE, ChordSubstitution.CHROMATIC_SLIDE,
        )

        assertTrue(recommendTechniques(single, placement = null).none { it in needingNext })
        assertTrue(recommendTechniques(single + recommendNextChords(single).first(), placement = null).containsAll(needingNext))
    }

    @Test
    fun `치는 방식은 어떤 화음에나 모두 권한다`() = POSSIBLE_PROGRESSIONS.forEach { progression ->
        assertEquals(
            ChordPattern.entries - ChordPattern.BLOCK,
            recommendTechniques(progression, placement = null).filterIsInstance<ChordPattern>(),
        )
    }

    @Test
    fun `시대와 장르의 예제는 그 시대나 장르의 방법으로만 친다`() {
        val styles: List<ChordStyle> = ChordEra.entries + ChordGenre.entries
        styles.forEach { style ->
            val techniques = style.example.variation.techniques

            assertTrue("$style", techniques.isNotEmpty() && techniques.all { style in it.styles })
        }
    }
}
