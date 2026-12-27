package com.kintmin.domain.chord_studio.rule

import com.kintmin.domain.chord_studio.model.SongTheme
import com.kintmin.musictheory.PitchLetter
import com.kintmin.musictheory.PitchName
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class ThemeSongsTest {

    @Test
    fun `한 테마의 흐름은 모두 으뜸음이 같아, 흐름을 바꿔도 멜로디가 다른 높이로 옮겨 가지 않는다`() {
        SongTheme.entries.forEach { theme ->
            val tonics = theme.flows.associateWith { it.progression.tonic.pitchClass }

            assertEquals("$tonics", 1, tonics.values.distinct().size)
        }
    }

    @Test
    fun `테마는 가락까지 얹어 들려주되, 이미 멜로디가 있는 곡에서는 얹지 않는다`() {
        SongTheme.entries.forEach { theme ->
            val progression = theme.flows.first().progression

            assertNotNull("$theme", singTune(theme.songOver(progression, placement = null), placement = null))
            assertNull("$theme", theme.songOver(progression, songAbove(lowest = 72).atStart()).tune)
        }
    }

    @Test
    fun `흐름은 다른 음으로 옮기거나 뒤에 더 이어도 알아보고, 도중에 다른 화음으로 가면 알아보지 않는다`() {
        SongTheme.entries.forEach { theme ->
            theme.flows.forEach { flow ->
                val moved = flow.progression.movedTo(PitchName(PitchLetter.E, accidental = -1))
                val cut = moved.take(moved.links.size - 1)
                val elsewhere = recommendNextChords(cut).first { !it.chord.isEnharmonicWith(moved.chords.last()) }

                assertEquals(flow, theme.flowOf(moved + recommendNextChords(moved).first()))
                assertNull("$flow", theme.flowOf(cut + elsewhere))
            }
        }
    }
}
