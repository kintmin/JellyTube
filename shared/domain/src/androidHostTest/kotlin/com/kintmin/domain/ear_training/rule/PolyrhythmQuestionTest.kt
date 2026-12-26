package com.kintmin.domain.ear_training.rule

import com.kintmin.domain.ear_training.model.EarTestLevel
import com.kintmin.domain.ear_training.model.EarTestPart
import com.kintmin.domain.ear_training.model.EarTestStep
import com.kintmin.domain.ear_training.model.Polyrhythm
import com.kintmin.domain.ear_training.model.PolyrhythmQuestion
import com.kintmin.domain.melody_studio.model.MelodyNote
import com.kintmin.domain.melody_studio.model.MelodyNoteLayer
import com.kintmin.domain.melody_studio.model.MelodyScore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test
import kotlin.random.Random

class PolyrhythmQuestionTest {

    private val questionsByLevel: Map<EarTestLevel, List<PolyrhythmQuestion>> = EarTestLevel.entries.associateWith { level ->
        val random = Random(level.ordinal)
        generateSequence(nextPolyrhythmQuestion(level, previous = null, random)) { nextPolyrhythmQuestion(level, it, random) }
            .take(200)
            .toList()
    }

    private val MelodyScore.upper: List<MelodyNote> get() = (layers.first() as MelodyNoteLayer).notes
    private val MelodyScore.lower: List<MelodyNote> get() = (layers.last() as MelodyNoteLayer).notes

    private fun gcd(a: Int, b: Int): Int = if (b == 0) a else gcd(b, a % b)

    @Test
    fun `난이도의 리듬이 모두 답으로 나오고 바로 앞 문제와 빠르기가 다르다`() {
        questionsByLevel.forEach { (level, questions) ->
            assertEquals(level.polyrhythms.toSet(), questions.map { it.answer }.toSet())
            questions.zipWithNext { previous, next -> assertNotEquals(previous.bpm, next.bpm) }
        }
    }

    @Test
    fun `두 리듬은 바퀴마다 저마다 고르게 울린다`() {
        questionsByLevel.values.flatten().forEach { question ->
            val score = question.soundOf(EarTestPart.WHOLE, chosen = null).score
            listOf(score.upper to question.answer.upper, score.lower to question.answer.lower).forEach { (notes, count) ->
                assertEquals(count * POLYRHYTHM_CYCLES, notes.size)
                assertEquals("$question", 1, notes.zipWithNext { note, next -> next.startTick - note.startTick }.distinct().size)
            }
        }
    }

    @Test
    fun `고급은 만나는 자리를 도드라지게 하지 않고 바퀴의 첫소리에서만 만난다`() {
        questionsByLevel.getValue(EarTestLevel.ADVANCED).forEach { question ->
            val score = question.soundOf(EarTestPart.WHOLE, chosen = null).score

            assertEquals(1, score.upper.distinctBy { it.midi to it.velocity }.size)
            assertEquals(1, score.lower.distinctBy { it.midi to it.velocity }.size)
            assertEquals("한 바퀴에 두 번 만나면 답이 둘이 된다", 1, gcd(question.answer.upper, question.answer.lower))
        }
    }

    @Test
    fun `풀이에서 알리는 소리는 그때 울리는 소리와 맞다`() {
        Polyrhythm.entries.forEach { answer ->
            Polyrhythm.entries.forEach { chosen ->
                val question = questionsByLevel.values.first().first().copy(answer = answer)
                val sound = question.soundOf(EarTestPart.SOLUTION, chosen)
                val pulses = sound.steps.mapNotNull { timed -> (timed.step as? EarTestStep.Pulse)?.let { timed.startTick to it } }

                assertEquals(sound.score.upper.map { it.startTick }, pulses.filter { it.second.upperOrder != null }.map { it.first })
                assertEquals(sound.score.lower.map { it.startTick }, pulses.filter { it.second.lowerOrder != null }.map { it.first })
                assertEquals(if (answer == chosen) 3 else 5, pulses.map { it.second.section }.distinct().size)
            }
        }
    }
}
