package com.kintmin.domain.chord_studio.rule

import com.kintmin.domain.chord_studio.model.ChordProgression
import com.kintmin.domain.chord_studio.model.ChordSample
import com.kintmin.domain.chord_studio.model.ChordVariation
import com.kintmin.domain.chord_studio.model.ChordVoicing
import com.kintmin.domain.chord_studio.model.LinkedChord
import com.kintmin.domain.chord_studio.model.SoundDirection
import com.kintmin.domain.chord_studio.model.ThemeFlow
import com.kintmin.musictheory.Chord
import com.kintmin.musictheory.ChordKind
import com.kintmin.musictheory.PitchName
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.random.Random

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

    /** 소리마다 앞에서 움직인 만큼. */
    private fun VoicedKeys.movesFrom(last: VoicedKeys): List<Int> = last.all.zip(all) { from, to -> to - from }

    @Test
    fun `높낮이를 고르면 맨 윗소리가 그쪽으로 가거나 몇 음만 한 걸음씩 그쪽으로 가고, 뭉개지지 않으며, 앞 화음의 소리는 그대로다`() =
        forEachSong(ChordVoicing.entries) { name, song, direction, nexts ->
            val before = voicedProgressionOf(song).chords.map { it.keys.all }
            nexts.filterIndexed { index, _ -> index % 9 == 0 }.forEach { next ->
                val voiced = song.keysWith(next)
                val (last, added) = voiced.takeLast(2)

                if (last.upper.last() == added.upper.last()) {
                    val moves = added.movesFrom(last)
                    assertTrue("$name $next $moves", last.all.size == added.all.size && moves.any { it != 0 })
                    assertTrue("$name $next $moves", moves.all { it == 0 || abs(it) <= 2 && direction.leads(0, it) })
                } else {
                    assertTrue("$name $next", direction.leads(last.upper.last(), added.upper.last()))
                }
                assertTrue("$name $next ${added.all}", isClear(added.bass, added.upper) && added.all.all { it in LOWEST_KEY..HIGHEST_KEY })
                assertEquals("$name $next", before, voiced.dropLast(1).map { it.all })
            }
        }

    /** 근음마다 어느 높이에서 울리든. */
    private val majorTriads: List<ChordSample.Varied> = PitchName.COMMON.flatMap { root ->
        val major = Chord(root, ChordKind.MAJOR)
        listOf(0, 5, 7, 9).map { step -> Chord(PitchName.COMMON[(root.pitchClass + step) % 12], ChordKind.MAJOR) }
            .map { songOf(progressionOf(listOf(it, major))) }
    }

    private fun ChordSample.Varied.movesTo(kind: ChordKind, direction: SoundDirection): List<Int> {
        val next = LinkedChord(progression.chords.last().copy(kind = kind), move = null)
        val (last, added) = keysWith(listOf(next).heading(direction, this, progression.links.size, placement = null).single()).takeLast(2)
        return added.movesFrom(last)
    }

    @Test
    fun `음 하나만 바뀐 화음을 높이거나 낮추면 그 음만 한 걸음 옮기고 나머지는 그대로 둔다`() = majorTriads.forEach { song ->
        mapOf(
            (ChordKind.SUS_4 to SoundDirection.UP) to 1,
            (ChordKind.AUGMENTED to SoundDirection.UP) to 1,
            (ChordKind.MINOR to SoundDirection.DOWN) to -1,
            (ChordKind.SUS_2 to SoundDirection.DOWN) to -2,
        ).forEach { (next, step) ->
            val (kind, direction) = next

            assertEquals("$song $next", setOf(0, step), song.movesTo(kind, direction).toSet())
        }
    }

    @Test
    fun `베이스는 그쪽으로 5도 안에서만 가고, 근음이 같으면 옥타브로 뛰지 않고 머문다`() =
        forEachSong(listOf(ChordVoicing.CLOSE)) { name, song, direction, nexts ->
            nexts.forEach { next ->
                val (last, added) = song.keysWith(next).takeLast(2)

                if (direction.leads(last.bass, added.bass)) assertTrue("$name $next", abs(added.bass - last.bass) <= 7)
                if (last.bass.isSameNoteAs(added.bass)) assertEquals("$name $next", last.bass, added.bass)
            }
        }

    @Test
    fun `만들던 곡의 앞 화음에 이은 첫 화음도 그 화음에서부터 높이거나 낮춘다`() = SoundDirection.entries.forEach { direction ->
        val (first, second) = ThemeFlow.entries.first().progression.chords
        val whole = songOf(progressionOf(listOf(first, second)))
        val following = songOf(progressionOf(listOf(second), preceding = listOf(first)))
        val nexts = recommendNextChords(ChordProgression(first))

        assertEquals("$direction", nexts.heading(direction, whole, 1, null), nexts.heading(direction, following, 0, null))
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
    fun `거듭 같은 쪽을 골라도 더 갈 데가 없는 화음은 권하지 않을 뿐, 맨 윗소리가 되돌아가지 않는다`() = SoundDirection.entries.forEach { direction ->
        var song = songOf(ChordProgression(ChordKind.MAJOR))
        repeat(16) {
            song = song.copy(progression = song.progression + (song.nexts(direction).firstOrNull() ?: return@repeat))
        }
        val tops = voicedProgressionOf(song).chords.map { it.keys.upper.last() }

        assertTrue("$direction $tops", tops.size > 4 && tops.zipWithNext().all { (from, to) -> from == to || direction.leads(from, to) })
    }

    /** 거듭 낮추면 속소리를 놓을 자리가 모자라, 속소리가 맨 윗소리를 넘어가기 쉽다. */
    @Test
    fun `어떤 화음으로 거듭 이어 가든 권하는 화음은 모두 고른 쪽으로 간다`() {
        val random = Random(seed = 1)
        SoundDirection.entries.forEach { direction ->
            PitchName.COMMON.forEach { root ->
                val kind = listOf(ChordKind.MAJOR, ChordKind.MINOR_7, ChordKind.DOMINANT_7).random(random)
                generateSequence(songOf(ChordProgression(Chord(root, kind)))) { song ->
                    val nexts = song.nexts(direction)
                    nexts.shuffled(random).take(12).forEach { next ->
                        val (last, added) = song.keysWith(next).takeLast(2).map { it.upper.last() }
                        assertTrue("$direction $last $added $next ${song.progression}", last == added || direction.leads(last, added))
                    }
                    nexts.randomOrNull(random)?.let { song.copy(progression = song.progression + it) }
                }.take(8).last()
            }
        }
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
