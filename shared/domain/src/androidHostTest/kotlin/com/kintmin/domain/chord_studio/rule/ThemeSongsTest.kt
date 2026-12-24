package com.kintmin.domain.chord_studio.rule

import com.kintmin.domain.chord_studio.model.SongTheme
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
}
