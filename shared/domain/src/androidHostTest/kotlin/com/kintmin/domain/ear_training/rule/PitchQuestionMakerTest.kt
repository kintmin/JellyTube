package com.kintmin.domain.ear_training.rule

import com.kintmin.domain.ear_training.model.LessonQuestions
import com.kintmin.domain.ear_training.model.PitchQuestion
import com.kintmin.domain.ear_training.model.PitchTest
import com.kintmin.domain.ear_training.model.Tonality
import com.kintmin.musictheory.Pitch.Companion.SEMITONES_PER_OCTAVE
import kotlin.math.abs
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PitchQuestionMakerTest {

    private fun questionsOf(test: PitchTest, tonality: Tonality = Tonality.MAJOR): List<PitchQuestion> {
        val random = Random(1)
        return generateSequence(nextPitchQuestion(test, tonality, previous = null, random)) {
            nextPitchQuestion(test, tonality, previous = it, random)
        }.take(2_000).toList()
    }

    @Test
    fun `정답은 늘 고를 수 있는 건반이고 고르라고 한 수와 같다`() {
        PitchTest.entries.forEach { test ->
            Tonality.entries.forEach { tonality ->
                questionsOf(test, tonality).forEach { question ->
                    assertEquals(test.noteCount, question.answer.size)
                    assertTrue("$question", test.keysIn(tonality).containsAll(question.answer))
                }
            }
        }
    }

    @Test
    fun `고를 수 있는 건반은 모두 정답으로 나온다`() {
        PitchTest.entries.forEach { test ->
            Tonality.entries.forEach { tonality ->
                assertEquals(test.keysIn(tonality), questionsOf(test, tonality).flatMap { it.answer }.toSet())
            }
        }
    }

    @Test
    fun `두 음으로 줄이면 그 둘만 나오고 앞 문제와 같은 음도 이어 나온다`() {
        val asked = LessonQuestions.Pitches(PitchTest.RELATIVE_NOTE, Tonality.MINOR, keys = setOf(4, 8))
        val random = Random(1)
        fun nextTo(previous: PitchQuestion?) = nextPitchQuestion(asked, previous, random)
        val questions = generateSequence(nextTo(null), ::nextTo).take(200).toList()

        assertEquals(asked.keys, questions.flatMap { it.answer }.toSet())
        questions.zipWithNext { previous, next -> assertNotEquals(previous.doMidi, next.doMidi) }
        assertTrue(questions.zipWithNext().any { (previous, next) -> previous.answer == next.answer })
    }

    @Test
    fun `단조의 한 음은 솔과 솔샤프를 모두 내고 다른 검은건반은 내지 않는다`() {
        assertEquals(setOf(0, 2, 4, 5, 7, 8, 9, 11), PitchTest.RELATIVE_NOTE.keysIn(Tonality.MINOR))
    }

    @Test
    fun `단조의 화음은 미 위에서만 솔을 반음 올린다`() {
        val answers = questionsOf(PitchTest.RELATIVE_CHORD, Tonality.MINOR).map { it.answer }.toSet()

        assertTrue(setOf(4, 8, 11) in answers)
        assertTrue(setOf(4, 7, 11) !in answers)
        assertEquals(listOf(setOf(4, 8, 11)), answers.filter { 8 in it })
    }

    @Test
    fun `절대 음감은 앞 문제에서 한 옥타브 넘게 떨어진 다른 음을 낸다`() {
        listOf(PitchTest.ABSOLUTE_NOTE, PitchTest.ABSOLUTE_CHORD).forEach { test ->
            questionsOf(test).zipWithNext { previous, next ->
                val distance = abs(previous.midis.first() - next.midis.first())
                assertTrue("$previous $next", distance > SEMITONES_PER_OCTAVE && distance % SEMITONES_PER_OCTAVE != 0)
            }
        }
    }

    @Test
    fun `상대 음감은 문제마다 도의 높이와 정답이 바뀐다`() {
        listOf(PitchTest.RELATIVE_NOTE, PitchTest.RELATIVE_CHORD).forEach { test ->
            Tonality.entries.forEach { tonality ->
                questionsOf(test, tonality).zipWithNext { previous, next ->
                    assertNotEquals(previous.doMidi, next.doMidi)
                    assertNotEquals(previous.answer, next.answer)
                }
            }
        }
    }
}
