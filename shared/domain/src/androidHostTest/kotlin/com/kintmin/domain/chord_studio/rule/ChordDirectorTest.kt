package com.kintmin.domain.chord_studio.rule

import com.kintmin.domain.chord_studio.model.ChordProgression
import com.kintmin.domain.chord_studio.model.ChordSample
import com.kintmin.domain.chord_studio.model.ChordVariation
import com.kintmin.domain.chord_studio.model.ChordVoicing
import com.kintmin.domain.chord_studio.model.LinkedChord
import com.kintmin.domain.chord_studio.model.SoundDirection
import com.kintmin.domain.chord_studio.model.ThemeFlow
import com.kintmin.musictheory.ChordKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ChordDirectorTest {

    private fun songOf(progression: ChordProgression, voicing: ChordVoicing = ChordVoicing.CLOSE) =
        ChordSample.Varied(progression, ChordVariation(voicing = voicing))

    private fun ChordSample.Varied.nexts(direction: SoundDirection): List<LinkedChord> =
        recommendNextChords(progression).heading(direction, this, progression.links.size, placement = null)

    private fun ChordSample.Varied.keysWith(next: LinkedChord): List<VoicedKeys> =
        voicedProgressionOf(copy(progression = progression + next)).chords.map { it.keys }

    private fun forEachSong(
        voicings: List<ChordVoicing>,
        check: (name: String, song: ChordSample.Varied, direction: SoundDirection, nexts: List<LinkedChord>) -> Unit,
    ) = POSSIBLE_PROGRESSIONS.filterIndexed { index, _ -> index % 13 == 0 }.forEach { progression ->
        voicings.forEach { voicing ->
            val song = songOf(progression, voicing)
            SoundDirection.entries.forEach { check("$voicing $it $progression", song, it, song.nexts(it)) }
        }
    }

    @Test
    fun `높낮이를 고르면 맨 윗소리가 앞 화음보다 그쪽으로 가고, 뭉개지지 않으며, 앞 화음의 소리는 그대로다`() =
        forEachSong(ChordVoicing.entries) { name, song, direction, nexts ->
            val before = voicedProgressionOf(song).chords.map { it.keys.all }
            nexts.filterIndexed { index, _ -> index % 9 == 0 }.forEach { next ->
                val voiced = song.keysWith(next)
                val (last, added) = voiced.takeLast(2)

                assertTrue("$name $next", direction.leads(last.upper.last(), added.upper.last()))
                assertTrue("$name $next ${added.all}", isClear(added.bass, added.upper) && added.all.all { it in LOWEST_KEY..HIGHEST_KEY })
                assertEquals("$name $next", before, voiced.dropLast(1).map { it.all })
            }
        }

    @Test
    fun `길 자체가 거꾸로 들리는 화음을 맨 뒤에 두고, 나머지는 베이스까지 그쪽으로 가거나 머무는 것부터 권한다`() =
        forEachSong(listOf(ChordVoicing.CLOSE)) { name, song, direction, nexts ->
            val isContrary = nexts.map { next -> next.move?.leaning.let { it != null && it != direction } }
            val isBassAgainst = nexts.filterIndexed { index, _ -> !isContrary[index] }.map { next ->
                val (last, added) = song.keysWith(next).takeLast(2)
                added.bass != last.bass && !direction.leads(last.bass, added.bass)
            }

            assertEquals(name, isContrary.sorted(), isContrary)
            assertEquals(name, isBassAgainst.sorted(), isBassAgainst)
        }

    @Test
    fun `몇째 화음을 고르든 위로도 아래로도 이을 화음이 있다`() = ThemeFlow.entries.map { it.progression }.forEach { flow ->
        val long = flow.copy(links = flow.links + flow.links)
        (1..long.links.size).forEach { count ->
            val song = songOf(long.take(count))
            SoundDirection.entries.forEach { direction ->
                val familiar = recommendNextChords(song.progression).arrangedFor(feeling = null).matching

                assertTrue("$count $direction $flow", familiar.heading(direction, song, count, placement = null).isNotEmpty())
            }
        }
    }

    @Test
    fun `거듭 같은 쪽을 골라도 더 갈 데가 없는 화음은 권하지 않을 뿐, 소리가 되돌아가지 않는다`() = SoundDirection.entries.forEach { direction ->
        var song = songOf(ChordProgression(ChordKind.MAJOR))
        repeat(16) {
            song = song.copy(progression = song.progression + (song.nexts(direction).firstOrNull() ?: return@repeat))
        }
        val tops = voicedProgressionOf(song).chords.map { it.keys.upper.last() }

        assertTrue("$direction $tops", tops.size > 4 && tops.zipWithNext().all { (from, to) -> direction.leads(from, to) })
    }

    @Test
    fun `앞 화음이 없거나, 가락을 얹었거나 곡에 멜로디가 있어 화음이 그 아래를 받칠 때는 높낮이를 고르지 않는다`() {
        val song = songOf(ThemeFlow.entries.first().progression)
        val sung = song.copy(tune = recommendTunes(song, placement = null, feeling = null, count = 1).first())
        val afterChord = song.copy(progression = song.progression.after(preceding = song.progression.chords.take(1)))

        assertTrue(song.canDirect(1, placement = null) && afterChord.canDirect(0, placement = null))
        assertFalse(song.canDirect(0, placement = null))
        assertFalse(sung.canDirect(1, placement = null))
        assertFalse(song.canDirect(1, songAbove(67).atStart()))
    }

    @Test
    fun `높인 화음을 나눠 끼운 화음은 높낮이를 이어받지 않고, 바꾼 화음은 고른 대로 따른다`() {
        val flow = ThemeFlow.entries.first().progression
        val raised = flow.replacing(1, flow.chords[1], SoundDirection.UP)

        val inserted = checkNotNull(raised.splitting(1)).run { replacing(2, chords[0]) }
        assertEquals(listOf(SoundDirection.UP, null), inserted.links.slice(1..2).map { it.direction })
        assertEquals(SoundDirection.UP, raised.replacing(1, flow.chords[0]).links[1].direction)
        assertEquals(flow, raised.replacing(1, flow.chords[1], direction = null))
    }
}
