package com.kintmin.domain.ear_training.rule

import com.kintmin.domain.ear_training.model.PitchQuestion
import com.kintmin.domain.ear_training.model.PitchTest
import com.kintmin.musictheory.Pitch.Companion.SEMITONES_PER_OCTAVE
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.random.Random

class PitchQuestionMakerTest {

    private fun questionsOf(test: PitchTest): List<PitchQuestion> {
        val random = Random(1)
        return generateSequence(nextPitchQuestion(test, previous = null, random)) {
            nextPitchQuestion(test, previous = it, random)
        }.take(2_000).toList()
    }

    @Test
    fun `정답은 늘 고를 수 있는 건반이고 고르라고 한 수와 같다`() {
        PitchTest.entries.forEach { test ->
            questionsOf(test).forEach { question ->
                assertEquals(test.noteCount, question.answer.size)
                assertTrue("$question", test.keys.containsAll(question.answer))
            }
        }
    }

    @Test
    fun `고를 수 있는 건반은 모두 정답으로 나온다`() {
        PitchTest.entries.forEach { test ->
            assertEquals(test.keys, questionsOf(test).flatMap { it.answer }.toSet())
        }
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
            questionsOf(test).zipWithNext { previous, next ->
                assertNotEquals(previous.doMidi, next.doMidi)
                assertNotEquals(previous.answer, next.answer)
            }
        }
    }
}
