package com.kintmin.domain.ear_training.rule

import com.kintmin.domain.ear_training.model.BassLineQuestion
import com.kintmin.musictheory.Interval
import com.kintmin.musictheory.Pitch.Companion.SEMITONES_PER_OCTAVE
import com.kintmin.musictheory.Scale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.random.Random

private const val SOL = 7
private const val TI = 11

class BassLineQuestionMakerTest {

    private val questions: List<BassLineQuestion> = Random(1).let { random ->
        generateSequence(nextBassLineQuestion(previous = null, random)) { nextBassLineQuestion(it, random) }.take(2_000).toList()
    }

    @Test
    fun `고를 수 있는 건반은 모두 정답으로 나오고 그 밖의 건반은 나오지 않는다`() {
        assertTrue(questions.all { it.answer.size == BASS_LINE_LENGTH })
        assertEquals(BASS_LINE_KEYS, questions.flatMap { it.answer }.toSet())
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
    fun `시 위에는 딸림화음이 울리고 나머지는 베이스가 근음이다`() {
        questions.forEach { question ->
            question.chords.zip(question.answer) { chord, answer ->
                val root = question.doMidi + if (answer == TI) SOL else answer
                val aboveRoot = chord.map { (it - root).mod(SEMITONES_PER_OCTAVE) }.toSet()
                assertTrue("$question", aboveRoot == setOf(0, 4, 7) || aboveRoot == setOf(0, 3, 7))
            }
        }
    }

    @Test
    fun `도와 시, 시와 라 사이는 한 걸음으로 들린다`() {
        questions.forEach { question ->
            question.bass.zip(question.answer).zipWithNext { (from, fromKey), (to, toKey) ->
                if (fromKey == TI || toKey == TI) {
                    assertTrue("$question", abs(from - to) <= Interval.MAJOR_SECOND.semitones)
                }
            }
        }
    }

    @Test
    fun `모든 음은 그 문제의 도로 세운 장음계 안에 있다`() {
        questions.forEach { question ->
            val classes = question.chords.flatten().map { (it - question.doMidi).mod(SEMITONES_PER_OCTAVE) }
            assertTrue("$question", Scale.IONIAN.pitchClasses.containsAll(classes))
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
        questions.zipWithNext { previous, next ->
            assertNotEquals(previous.doMidi, next.doMidi)
            assertNotEquals(previous.answer, next.answer)
        }
    }
}
