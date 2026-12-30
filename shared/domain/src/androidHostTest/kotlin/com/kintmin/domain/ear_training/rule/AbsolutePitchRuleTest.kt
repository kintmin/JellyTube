package com.kintmin.domain.ear_training.rule

import com.kintmin.musictheory.Pitch.Companion.SEMITONES_PER_OCTAVE
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.random.Random

class AbsolutePitchRuleTest {

    @Test
    fun `열두 음을 한 번씩 내고 앞 음과 한 옥타브 넘게 떨어뜨린다`() {
        repeat(300) { seed ->
            val questions = absolutePitchQuestions(Random(seed))

            assertEquals((0 until SEMITONES_PER_OCTAVE).toSet(), questions.map { it.answer.single() }.toSet())
            assertEquals(ABSOLUTE_PITCH_QUESTION_COUNT, questions.size)
            questions.map { it.midis.single() }.zipWithNext { previous, next ->
                assertTrue("$previous $next", abs(next - previous) > SEMITONES_PER_OCTAVE)
            }
        }
    }

    @Test
    fun `반음은 옥타브의 끝에서도 이어진다`() {
        assertTrue(isSemitoneApart(0, 11) && isSemitoneApart(11, 0) && isSemitoneApart(4, 5))
        assertTrue(!isSemitoneApart(0, 0) && !isSemitoneApart(0, 2))
    }
}
