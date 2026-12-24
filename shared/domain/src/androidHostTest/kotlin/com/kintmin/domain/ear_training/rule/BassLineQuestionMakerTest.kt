package com.kintmin.domain.ear_training.rule

import com.kintmin.domain.ear_training.model.BassLineQuestion
import com.kintmin.domain.ear_training.model.Tonality
import com.kintmin.domain.melody_studio.model.MelodyNoteLayer
import com.kintmin.musictheory.Interval
import com.kintmin.musictheory.Pitch.Companion.SEMITONES_PER_OCTAVE
import kotlin.math.abs
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

private const val DOMINANT = 7
private const val LEADING = 11

class BassLineQuestionMakerTest {

    private val questionsByTonality: Map<Tonality, List<BassLineQuestion>> = Tonality.entries.associateWith { tonality ->
        val random = Random(1)
        generateSequence(nextBassLineQuestion(tonality, previous = null, random)) { nextBassLineQuestion(tonality, it, random) }
            .take(2_000)
            .toList()
    }
    private val questions = questionsByTonality.values.flatten()

    private val BassLineQuestion.basses get() = bass.map { (it - tonicMidi).mod(SEMITONES_PER_OCTAVE) }

    @Test
    fun `고를 수 있는 건반은 모두 정답으로 나오고 그 밖의 건반은 나오지 않는다`() {
        assertTrue(questions.all { it.answer.size == BASS_LINE_LENGTH })
        questionsByTonality.forEach { (tonality, questions) ->
            assertEquals(tonality.bassLineKeys, questions.flatMap { it.answer }.toSet())
        }
        assertEquals(setOf(0, 2, 4, 5, 7, 8, 9), Tonality.MINOR.bassLineKeys)
    }

    @Test
    fun `정답은 가장 낮게 울리고 위의 음들과 뚜렷이 떨어진다`() {
        questions.forEach { question ->
            question.chords.forEach { chord ->
                assertTrue("$question", chord.drop(1).all { it - chord.first() > Interval.PERFECT_FOURTH.semitones })
            }
        }
    }

    @Test
    fun `으뜸음의 반음 아래에는 딸림화음이 울리고 나머지는 베이스가 근음이다`() {
        questions.forEach { question ->
            question.chords.zip(question.basses) { chord, bass ->
                val root = question.tonicMidi + if (bass == LEADING) DOMINANT else bass
                val aboveRoot = chord.map { (it - root).mod(SEMITONES_PER_OCTAVE) }.toSet()
                assertTrue("$question", aboveRoot == setOf(0, 4, 7) || aboveRoot == setOf(0, 3, 7))
            }
        }
    }

    @Test
    fun `으뜸음과 그 아래로 한 걸음 내려간 음은 붙은 높이로 들린다`() {
        questions.forEach { question ->
            question.bass.zip(question.basses).zipWithNext { (from, fromBass), (to, toBass) ->
                if (setOf(fromBass, toBass) in setOf(setOf(0, LEADING), setOf(0, LEADING - 1))) {
                    assertTrue("$question", abs(from - to) <= Interval.MAJOR_SECOND.semitones)
                }
            }
        }
    }

    @Test
    fun `단조에는 라 솔 파 미로 내려오는 베이스가 나오고 한 걸음씩 내려간다`() {
        val descending = questionsByTonality.getValue(Tonality.MINOR).filter { it.answer == listOf(9, 7, 5, 4) }

        assertTrue(descending.isNotEmpty())
        descending.forEach { assertEquals(listOf(-2, -2, -1), it.bass.zipWithNext { from, to -> to - from }) }
    }

    @Test
    fun `채점한 뒤 으뜸음과 그 아래 음은 하나만 울린 문제에서도 붙은 높이로 들린다`() {
        fun BassLineQuestion.midiOf(fromTonic: Int) =
            (soundOfKey(tonality.keyOf(fromTonic)).layers.single() as MelodyNoteLayer).notes.single().midi

        questions.forEach { question ->
            val below = listOf(LEADING - 1, LEADING)
            below.filter { 0 in question.basses || it in question.basses }.forEach {
                assertEquals("$question", SEMITONES_PER_OCTAVE - it, question.midiOf(0) - question.midiOf(it))
            }
        }
    }

    @Test
    fun `모든 음은 그 문제의 조 안에 있다`() {
        questions.forEach { question ->
            val classes = question.chords.flatten().map { (it - question.tonicMidi).mod(SEMITONES_PER_OCTAVE) }
            assertTrue("$question", question.tonality.run { scale.pitchClasses + leadingScale.pitchClasses }.containsAll(classes))
        }
    }

    @Test
    fun `베이스는 화음마다 움직인다`() {
        questions.forEach { question ->
            question.answer.zipWithNext { from, to -> assertNotEquals("$question", from, to) }
        }
    }

    @Test
    fun `문제마다 도의 높이와 정답이 바뀐다`() {
        questionsByTonality.values.forEach { questions ->
            questions.zipWithNext { previous, next ->
                assertNotEquals(previous.tonicMidi, next.tonicMidi)
                assertNotEquals(previous.answer, next.answer)
            }
        }
    }
}
