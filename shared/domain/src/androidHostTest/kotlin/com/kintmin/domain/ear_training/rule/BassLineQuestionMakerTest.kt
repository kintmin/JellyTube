package com.kintmin.domain.ear_training.rule

import com.kintmin.domain.ear_training.model.BassLineQuestion
import com.kintmin.musictheory.Interval
import com.kintmin.musictheory.Pitch.Companion.SEMITONES_PER_OCTAVE
import com.kintmin.musictheory.Scale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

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
    fun `정답은 화음의 근음이고 그 위의 음들과 뚜렷이 떨어져 가장 낮게 울린다`() {
        questions.forEach { question ->
            question.chords.forEach { chord ->
                val bass = chord.first()
                val aboveBass = chord.drop(1).map { (it - bass).mod(SEMITONES_PER_OCTAVE) }.toSet()
                assertTrue("$question", aboveBass == setOf(0, 4, 7) || aboveBass == setOf(0, 3, 7))
                assertTrue("$question", chord.drop(1).all { it - bass > Interval.PERFECT_FOURTH.semitones })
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
