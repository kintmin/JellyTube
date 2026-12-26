package com.kintmin.domain.chord_studio.rule

import com.kintmin.domain.melody_studio.model.MelodyNote
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class AddAndOmitPatternsTest {

    private val chordLength = 4 * BEAT

    /** 아래에 깔린 화음은 가락보다 여리다. */
    private fun forEachMelody(
        play: VoicedProgression.() -> Phrase,
        check: (name: String, chord: ChordVoices, melody: List<MelodyNote>) -> Unit,
    ) = POSSIBLE_VOICES.forEach { voices ->
        val phrase = voices.play()
        voices.chords.forEachIndexed { index, chord ->
            val melody = phrase.upper.part(index, chordLength).filter { it.velocity > FAINT }.sortedBy { it.startTick }
            check("${voices.name} $index", chord, melody)
        }
    }

    @Test
    fun `경과음은 화음음 사이를 온음 이하의 걸음으로 잇는 화음 밖의 음이다`() = forEachMelody({ passingTones() }) { name, chord, melody ->
        val passing = melody.indices.filter { melody[it].midi % 12 !in chord.pitchClasses }

        assertTrue(name, passing.isNotEmpty())
        passing.forEach { index ->
            assertTrue(name, melody[index].midi - melody[index - 1].midi in 1..2)
            assertTrue(name, melody[index + 1].midi - melody[index].midi in 1..2)
        }
    }

    @Test
    fun `경과음의 가락은 올라갈 데가 적은 높은 화음에서도 다섯 박을 하나씩 딛는다`() {
        val melody = voiced(listOf(54, 73, 78, 82), beatsPerBar = 5).passingTones().upper.filter { it.velocity == ACCENT }

        assertEquals(List(5) { it * BEAT }, melody.starts)
    }

    @Test
    fun `이웃음은 화음 밖의 바로 옆 음에 갔다가 제자리로 돌아온다`() = forEachMelody({ neighborTones() }) { name, chord, melody ->
        melody.chunked(3).forEach { (home, neighbor, back) ->
            assertEquals(name, home.midi, back.midi)
            assertTrue(name, home.midi % 12 in chord.pitchClasses && neighbor.midi % 12 !in chord.pitchClasses)
            assertTrue(name, abs(neighbor.midi - home.midi) in 1..2)
        }
    }

    @Test
    fun `떨기는 윗음에서 시작해 맨 위 음에서 끝난다`() = forEachMelody({ trill() }) { name, chord, melody ->
        assertTrue(name, melody.first().midi - chord.top in 1..2)
        assertEquals(name, chord.top, melody.last().midi)
        assertEquals(name, setOf(melody.first().midi, chord.top), melody.keys.toSet())
    }

    @Test
    fun `가운데 비우기는 장단을 가르는 3도를 남기지 않는다`() = POSSIBLE_VOICES.forEach { voices ->
        val phrase = voices.omittedThird()
        voices.chords.forEachIndexed { index, chord ->
            val intervals = phrase.notes.part(index, chordLength).keys.map { (it - chord.bass).mod(12) }
            assertTrue("${chord.keys.all}", intervals.none { it in 3..4 })
        }
    }

    @Test
    fun `하나씩 늘리기는 앞을 되풀이하며 한 음씩 길어지고 줄이기는 짧아진다`() {
        val voices = voiced(C_MAJOR)
        fun groupsOf(phrase: Phrase) = (phrase.bass.starts + Int.MAX_VALUE).zipWithNext { from, until ->
            phrase.upper.filter { it.startTick in from until until }.keys
        }
        val figure = groupsOf(voices.additiveProcess()).last()

        assertEquals(4, figure.distinct().size)
        assertEquals((1..4).map { figure.take(it) }, groupsOf(voices.additiveProcess()))
        assertEquals((4 downTo 1).map { figure.take(it) }, groupsOf(voices.subtractiveProcess()))
    }
}
