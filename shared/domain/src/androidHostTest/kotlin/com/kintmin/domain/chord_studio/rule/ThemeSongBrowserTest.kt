package com.kintmin.domain.chord_studio.rule

import com.kintmin.domain.chord_studio.model.ChordPlacement
import com.kintmin.domain.chord_studio.model.ChordSample
import com.kintmin.domain.chord_studio.model.SongTheme
import com.kintmin.domain.melody_studio.model.MelodyScore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemeSongBrowserTest {

    private val emptySong = ChordPlacement(MelodyScore(), layerIndex = null, startTick = 0)

    private fun forEachBrowsing(check: (SongTheme, List<ChordSample.Varied>, ChordPlacement?) -> Unit) {
        listOf(null, emptySong).forEach { placement ->
            SongTheme.entries.forEach { theme ->
                val songs = theme.flows.map { theme.songOver(it.progression, placement) }
                check(theme, theme.browse(songs, placement).take(12).toList(), placement)
            }
        }
    }

    @Test
    fun `테마가 정한 곡부터 들려주고, 바꿀 때마다 화음의 흐름과 멜로디의 리듬이 함께 달라진다`() = forEachBrowsing { theme, songs, placement ->
        assertEquals(theme.songOver(theme.flows.first().progression, placement), songs.first())
        songs.zipWithNext().forEach { (one, next) ->
            assertNotEquals("$theme", theme.flowOf(one.progression), theme.flowOf(next.progression))
            assertNotEquals("$theme", one.tune?.rhythm, next.tune?.rhythm)
        }
    }

    @Test
    fun `들은 곡은 다시 나오지 않는다`() = forEachBrowsing { theme, songs, placement ->
        val heard = songs.map { singTune(it, placement)?.notes }

        assertTrue("$theme", heard.size > theme.flows.size)
        assertEquals("$theme", heard, heard.distinct())
    }

    @Test
    fun `보이싱과 치는 방식, 빠르기, 세기는 테마가 정한 그대로다`() = forEachBrowsing { theme, songs, _ ->
        assertEquals("$theme", setOf(theme.plan.variation), songs.map { it.variation }.toSet())
    }
}
