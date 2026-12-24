package com.kintmin.domain.ear_training.rule

import com.kintmin.domain.ear_training.model.EarTestLevel
import com.kintmin.domain.ear_training.model.EarTestSound
import com.kintmin.domain.ear_training.model.MelodyDictationQuestion
import com.kintmin.domain.ear_training.model.MelodyDictationQuestion.Companion.CELLS_PER_BAR
import com.kintmin.domain.ear_training.model.MelodyDictationQuestion.Companion.CELLS_PER_BEAT
import com.kintmin.domain.ear_training.model.MelodyDictationQuestion.Companion.STEPS
import com.kintmin.domain.melody_studio.model.MelodyNote.Companion.TICKS_PER_BEAT
import com.kintmin.domain.melody_studio.model.MelodyNoteLayer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.random.Random

class MelodyDictationQuestionTest {

    private val questions: Map<EarTestLevel, List<MelodyDictationQuestion>> = EarTestLevel.entries.associateWith { level ->
        val random = Random(1)
        generateSequence(nextMelodyDictationQuestion(level, previous = null, random)) { nextMelodyDictationQuestion(level, it, random) }
            .take(1_000)
            .toList()
    }

    private val MelodyDictationQuestion.moves get() = answer.toSortedMap().values.zipWithNext()
    private val MelodyDictationQuestion.leaps get() = moves.filter { (from, to) -> abs(to - from) > 1 }

    /** [melodyBar] 번째 마디부터 울린 멜로디. 도에서 센 반음 수를 정답과 같은 칸에 놓는다. */
    private fun MelodyDictationQuestion.semitonesIn(sound: EarTestSound, melodyBar: Int): Map<Int, Int> {
        val startTick = melodyBar * sound.score.ticksPerBar
        val endTick = startTick + barCount * sound.score.ticksPerBar
        return sound.layerOf(isDrums = false).filter { it.startTick in startTick until endTick }.associate {
            (it.startTick - startTick) * CELLS_PER_BEAT / TICKS_PER_BEAT to it.midi - doMidi
        }
    }

    private fun EarTestSound.layerOf(isDrums: Boolean) =
        score.layers.map { it as MelodyNoteLayer }.single { it.instrument.isDrums == isDrums }.notes

    private val semitones = listOf(0, 2, 4, 5, 7, 9, 11, 12)
    private fun Map<Int, Int>.toSemitones() = mapValues { semitones[it.value] }

    @Test
    fun `격자 안의 음만 내고 마디마다 음이 있으며 으뜸화음의 음에서 시작하고 끝나고 앞 문제와 멜로디도 도의 높이도 다르다`() {
        questions.values.forEach { questions ->
            questions.forEach { question ->
                assertTrue(question.answer.keys.all { it in 0 until question.cellCount })
                assertEquals((0 until question.barCount).toSet(), question.answer.keys.map { it / CELLS_PER_BAR }.toSet())
                assertTrue(question.answer.values.all { it in STEPS })
                val steps = question.answer.toSortedMap().values
                assertTrue(listOf(steps.first(), steps.last()).all { it in setOf(0, 2, 4, 7) })
            }
            questions.zipWithNext { previous, next ->
                assertNotEquals(previous.answer, next.answer)
                assertNotEquals(previous.doMidi, next.doMidi)
            }
        }
    }

    @Test
    fun `초급은 옆 음으로만 움직이고 중급은 도미솔 안에서 고급은 솔시레 안에서도 뛴다`() {
        val tonic = setOf(0, 2, 4, 7)
        val dominant = setOf(1, 4, 6)
        fun Pair<Int, Int>.isIn(triad: Set<Int>) = first in triad && second in triad

        questions.getValue(EarTestLevel.BEGINNER).forEach { assertEquals(emptyList<Pair<Int, Int>>(), it.leaps) }
        questions.getValue(EarTestLevel.INTERMEDIATE).forEach { question ->
            assertTrue(question.leaps.isNotEmpty() && question.leaps.all { it.isIn(tonic) })
        }
        questions.getValue(EarTestLevel.ADVANCED).forEach { question ->
            assertTrue(question.leaps.any { it.isIn(tonic) } && question.leaps.any { it.isIn(dominant) })
            assertTrue(question.leaps.all { it.isIn(tonic) || it.isIn(dominant) })
        }
    }

    @Test
    fun `초급은 첫 음을 알려 주고 음이 시작하는 다른 칸에만 찍을 수 있다`() {
        questions.getValue(EarTestLevel.BEGINNER).forEach { question ->
            val first = question.answer.keys.min()
            assertEquals(mapOf(first to question.answer.getValue(first)), question.given)
            assertEquals(question.answer.keys - first, (0 until question.cellCount).filter(question::canPlaceAt).toSet())
        }
        (questions.getValue(EarTestLevel.INTERMEDIATE) + questions.getValue(EarTestLevel.ADVANCED)).forEach { question ->
            assertEquals(emptyMap<Int, Int>(), question.given)
            assertTrue((0 until question.cellCount).all(question::canPlaceAt))
        }
    }

    @Test
    fun `예비 박 한 마디 뒤에 정답과 똑같이 울리고 도부터 들으면 그 앞에 도가 울린다`() {
        questions.values.flatten().forEach { question ->
            listOf(question.sound, question.soundFromDo).forEach { sound ->
                val countInBar = sound.countInBars.single()
                assertEquals(question.answer.toSemitones(), question.semitonesIn(sound, countInBar + 1))
                assertEquals(sound.score.msOf((countInBar + 1) * sound.score.ticksPerBar), sound.leadInMs)
                assertTrue("예비 박에는 음이 없다", sound.layerOf(isDrums = false).none { note ->
                    note.startTick < (countInBar + 1) * sound.score.ticksPerBar && note.endTick > countInBar * sound.score.ticksPerBar
                })
            }
            val doLeadIn = question.soundFromDo.layerOf(isDrums = false)
                .filter { it.startTick < question.soundFromDo.countInBars.single() * question.soundFromDo.score.ticksPerBar }
            assertEquals(question.doMidi, doLeadIn.maxBy { it.startTick }.midi)
        }
    }

    @Test
    fun `하이햇은 예비 박부터 멜로디가 끝날 때까지 박마다 울린다`() {
        questions.values.map { it.first() }.forEach { question ->
            val sound = question.soundFromDo
            val firstBeat = sound.countInBars.single() * MelodyDictationQuestion.BEATS_PER_BAR
            val beatCount = (1 + question.barCount) * MelodyDictationQuestion.BEATS_PER_BAR

            assertEquals(List(beatCount) { (firstBeat + it) * TICKS_PER_BEAT }, sound.layerOf(isDrums = true).map { it.startTick })
        }
    }

    @Test
    fun `풀이는 찍은 멜로디를 먼저 정답을 나중에 들려주고 저마다 예비 박이 앞선다`() {
        questions.values.forEach { questions ->
            val (question, other) = questions
            val sound = question.soundOfComparison(other.answer)

            assertEquals(listOf(0, 1 + question.barCount), sound.countInBars)
            assertEquals(
                listOf(other.answer.toSemitones(), question.answer.toSemitones()),
                sound.countInBars.map { question.semitonesIn(sound, it + 1) },
            )
        }
    }
}
