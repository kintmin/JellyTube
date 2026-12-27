package com.kintmin.domain.chord_studio.rule

import com.kintmin.domain.chord_studio.model.ChordPattern
import com.kintmin.domain.chord_studio.model.ChordProgression
import com.kintmin.domain.chord_studio.model.ChordSample
import com.kintmin.domain.chord_studio.model.ChordVariation
import com.kintmin.domain.chord_studio.model.SongTheme
import com.kintmin.domain.chord_studio.model.ThemeFlow
import com.kintmin.domain.melody_studio.model.MelodyInstrument
import com.kintmin.domain.melody_studio.model.MelodyNote
import com.kintmin.domain.melody_studio.model.MelodyNoteLayer
import com.kintmin.domain.melody_studio.model.MelodyScore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CallAndResponseTest {

    private val answering = ChordVariation(pattern = ChordPattern.CALL_AND_RESPONSE)

    /** 테마마다 흐름 하나에, 서로 다르게 부르는 멜로디 몇 가지씩. */
    private val songs: List<ChordSample.Varied> = SongTheme.entries.flatMap { theme ->
        val song = theme.songOver(theme.flows.first().progression, placement = null).copy(variation = answering)
        recommendTunes(song, placement = null, feeling = null, count = 10).map { song.copy(tune = it) }
    }

    private fun playedBy(song: ChordSample.Varied): PlayedChords = voicedProgressionOf(song).playedBy(song.variation)

    /** 한 음씩 치는 것. 나머지는 화음을 받친다. */
    private fun PlayedChords.answers(): List<MelodyNote> =
        phrase.upper.groupBy { it.startTick }.values.filter { it.size == 1 }.map { it.single() }.sortedBy { it.startTick }

    @Test
    fun `멜로디가 움직이는 동안에는 받치기만 하고, 한 박 넘게 쉬거나 끄는 자리에서만 멜로디보다 낮게 대답한다`() = songs.forEach { song ->
        val played = playedBy(song)
        val melody = played.sing(checkNotNull(song.movedTune)).notes

        played.answers().forEach { answer ->
            val before = melody.last { it.startTick <= answer.startTick }
            assertTrue("${song.tune} $answer", answer.startTick - before.startTick >= BEAT)
            assertTrue("${song.tune} $answer", answer.midi < TUNE_BOTTOM)
        }
        assertTrue("${song.tune}", played.answers().isNotEmpty())
    }

    @Test
    fun `대답은 그때 울리는 화음의 음에서 시작하고, 화음에 없는 음은 음계 안에서만 지나가며, 끌고 있는 멜로디와 반음으로 부딪치지 않는다`() = songs.forEach { song ->
        val played = playedBy(song)
        val answers = played.answers()
        val melody = played.sing(checkNotNull(song.movedTune)).notes

        answers.forEachIndexed { index, answer ->
            val chord = played.spans.last { it.ticks.first <= answer.startTick }.chord
            val scale = scaleOver(chord.root, chord.tones, played.progression.scale)
            val isFirst = answers.getOrNull(index - 1)?.let { answer.startTick - it.startTick >= 2 * BEAT } ?: true
            assertTrue("$answer ${chord.tones}", answer.midi % 12 in if (isFirst) chord.tones else scale)
            val held = melody.last { it.startTick <= answer.startTick }.takeIf { it.endTick > answer.startTick }
            assertTrue("$answer $held", held == null || (held.midi - answer.midi).mod(12) !in listOf(1, 11))
        }
    }

    @Test
    fun `두 박짜리 가락 뒤에 두 박을 쉬면 그 가락의 리듬과 오르내림을 그대로 받아 대답한다`() {
        val call = listOf(0 to 72, EIGHTH to 74, BEAT to 76)
        val melody = (0..3).flatMap { bar -> call.map { (start, key) -> MelodyNote(bar * BAR + start, EIGHTH, key) } }
        val score = MelodyScore(layers = listOf(MelodyNoteLayer(MelodyInstrument.LEAD, melody)))
        val song = ChordSample.Varied(ThemeFlow.SINGING_TOGETHER.progression.take(4), answering)

        val answers = voicedProgressionOf(song, score.atStart()).playedBy(answering).answers()

        assertEquals((0..3).flatMap { bar -> call.map { (start, _) -> bar * BAR + 2 * BEAT + start } }, answers.map { it.startTick })
        answers.chunked(3).forEach { answer -> assertEquals("${answer.keys}", answer.keys.distinct().sorted(), answer.keys) }
    }

    @Test
    fun `멜로디가 없으면 앞의 두 박에 스스로 묻고, 뒤의 두 박에 같은 리듬으로 더 낮게 대답한다`() {
        val song = songs.first().copy(tune = null)

        listOf(song, song.copy(progression = song.progression.changingEveryHalfBar)).forEach { sample ->
            val upper = playedBy(sample).phrase.upper
            val topLine = upper.groupBy { it.startTick }.values.map { same -> same.maxBy { it.midi } }.sortedBy { it.startTick }
            val (calls, answers) = topLine.partition { it.startTick % BAR < 2 * BEAT }

            assertEquals(calls.map { it.startTick + 2 * BEAT }, answers.map { it.startTick })
            calls.zip(answers) { call, answer -> assertTrue("$call $answer", answer.midi < call.midi) }
        }
    }

    private val ChordProgression.changingEveryHalfBar: ChordProgression get() = copy(links = links.map { it.copy(halves = 1) })

    @Test
    fun `대답하던 음은 화음이 바뀌기 전에 그친다`() {
        val melody = listOf(MelodyNote(0, BEAT, 74), MelodyNote(BEAT, 6 * BEAT, 76))
        val score = MelodyScore(layers = listOf(MelodyNoteLayer(MelodyInstrument.LEAD, melody)))
        val song = ChordSample.Varied(ThemeFlow.SINGING_TOGETHER.progression.changingEveryHalfBar, answering)

        val played = voicedProgressionOf(song, score.atStart()).playedBy(answering)

        assertEquals(2, played.answers().size)
        played.answers().forEach { answer ->
            assertTrue("$answer", answer.endTick <= played.spans.last { it.ticks.first <= answer.startTick }.ticks.last)
        }
    }

    @Test
    fun `한 화음이 울리는 동안 여러 번 대답해도 받치는 화음은 대답하는 동안 비켜 있는다`() {
        val melody = List(8) { MelodyNote(it * 2 * BEAT, BEAT, 72 + it % 3 * 2) }
        val score = MelodyScore(layers = listOf(MelodyNoteLayer(MelodyInstrument.LEAD, melody)))
        val song = ChordSample.Varied(ThemeFlow.SINGING_TOGETHER.progression.take(4), answering)

        val played = voicedProgressionOf(song, score.atStart()).playedBy(answering)
        val answers = played.answers()

        assertEquals(2, answers.count { it.startTick < BAR && it.startTick % (2 * BEAT) == BEAT })
        (played.phrase.upper - answers.toSet()).forEach { held ->
            assertTrue("$held", answers.none { it.startTick < held.endTick && it.endTick > held.startTick })
        }
    }
}
