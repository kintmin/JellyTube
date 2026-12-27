package com.kintmin.presentation.ui.chord_studio.text

import com.kintmin.domain.chord_studio.model.ChordSample
import com.kintmin.domain.chord_studio.model.SongForm
import com.kintmin.domain.chord_studio.model.SongPartKind
import com.kintmin.domain.chord_studio.model.SongTheme
import com.kintmin.domain.chord_studio.model.TuneOrnament
import com.kintmin.domain.chord_studio.rule.arrange
import com.kintmin.domain.chord_studio.rule.progression
import com.kintmin.domain.chord_studio.rule.recommendContrasts
import com.kintmin.domain.chord_studio.rule.songOver
import org.junit.Assert.assertEquals
import org.junit.Test

class SongPartTextTest {

    private fun nameOf(kind: SongPartKind, song: ChordSample.Varied): String {
        val parts = arrange(song, SongForm.VARIATIONS, recommendContrasts(song, feeling = null), placement = null).parts
        return parts.single { it.kind == kind }.textIn(SongForm.VARIATIONS).name
    }

    private fun songOf(theme: SongTheme) = theme.songOver(theme.flows.first().progression, placement = null)

    @Test
    fun `장조와 단조를 바꾼 변주는 바꾼 뒤의 것으로 부른다`() {
        mapOf(SongTheme.RAINY_WINDOW to "장조", SongTheme.FIRST_SNOW to "단조").forEach { (theme, mode) ->
            val name = nameOf(SongPartKind.OTHER_MODE, songOf(theme))

            assertEquals("$theme", listOf(mode), listOf("장조", "단조").filter { it in name })
        }
    }

    @Test
    fun `이미 많이 꾸민 멜로디의 첫 변주는 꾸몄다고 하지 않는다`() {
        val song = songOf(SongTheme.RAINY_WINDOW)
        val names = listOf(TuneOrnament.NORMAL, TuneOrnament.RICH).map { ornament ->
            nameOf(SongPartKind.ORNAMENTED, song.copy(tune = song.tune?.copy(ornament = ornament)))
        }

        assertEquals(listOf(true, false), names.map { "꾸민" in it })
    }
}
