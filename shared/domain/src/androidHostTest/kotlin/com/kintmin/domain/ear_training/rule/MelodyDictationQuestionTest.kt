package com.kintmin.domain.ear_training.rule

import com.kintmin.domain.ear_training.model.EarTestLevel
import com.kintmin.domain.ear_training.model.EarTestSound
import com.kintmin.domain.ear_training.model.MelodyDictationQuestion
import com.kintmin.domain.ear_training.model.MelodyDictationQuestion.Companion.CELLS_PER_BAR
import com.kintmin.domain.ear_training.model.MelodyDictationQuestion.Companion.CELLS_PER_BEAT
import com.kintmin.domain.ear_training.model.MelodyDictationQuestion.Companion.STEPS
import com.kintmin.domain.ear_training.model.Tonality
import com.kintmin.domain.melody_studio.model.MelodyNote.Companion.TICKS_PER_BEAT
import com.kintmin.domain.melody_studio.model.MelodyNoteLayer
import kotlin.math.abs
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MelodyDictationQuestionTest {

    private val questionsByTonality: Map<Tonality, Map<EarTestLevel, List<MelodyDictationQuestion>>> = Tonality.entries.associateWith { tonality ->
        EarTestLevel.entries.associateWith { level ->
            val random = Random(1)
            generateSequence(nextMelodyDictationQuestion(level, tonality, previous = null, random)) { nextMelodyDictationQuestion(level, tonality, it, random) }
                .take(1_000)
                .toList()
        }
    }
    private val questionLists = questionsByTonality.values.flatMap { it.values }

    private fun questionsOf(level: EarTestLevel) = questionsByTonality.values.flatMap { it.getValue(level) }

    private val MelodyDictationQuestion.moves get() = answer.toSortedMap().values.zipWithNext()
    private val MelodyDictationQuestion.leaps get() = moves.filter { (from, to) -> abs(to - from) > 1 }

    /** [melodyBar] 번째 마디부터 울린 멜로디. 으뜸음에서 센 반음 수를 정답과 같은 칸에 놓는다. */
    private fun MelodyDictationQuestion.semitonesIn(sound: EarTestSound, melodyBar: Int): Map<Int, Int> {
        val startTick = melodyBar * sound.score.ticksPerBar
        val endTick = startTick + barCount * sound.score.ticksPerBar
        return sound.layerOf(isDrums = false).filter { it.startTick in startTick until endTick }.associate {
            (it.startTick - startTick) * CELLS_PER_BEAT / TICKS_PER_BEAT to it.midi - tonicMidi
        }
    }

    private fun EarTestSound.layerOf(isDrums: Boolean) =
        score.layers.map { it as MelodyNoteLayer }.single { it.instrument.isDrums == isDrums }.notes

    private fun MelodyDictationQuestion.semitonesOf(melody: Map<Int, Int>): Map<Int, Int> {
        val semitones = when (tonality) {
            Tonality.MAJOR -> listOf(0, 2, 4, 5, 7, 9, 11, 12)
            Tonality.MINOR -> listOf(0, 2, 3, 5, 7, 8, 11, 12)
        }
        return melody.mapValues { semitones[it.value] }
    }

    @Test
    fun `격자 안의 음만 내고 마디마다 음이 있으며 으뜸화음의 음에서 시작하고 끝나고 앞 문제와 멜로디도 으뜸음의 높이도 다르다`() {
        questionLists.forEach { questions ->
            questions.forEach { question ->
                assertTrue(question.answer.keys.all { it in 0 until question.cellCount })
                assertEquals((0 until question.barCount).toSet(), question.answer.keys.map { it / CELLS_PER_BAR }.toSet())
                assertTrue(question.answer.values.all { it in STEPS })
                val steps = question.answer.toSortedMap().values
                assertTrue(listOf(steps.first(), steps.last()).all { it in setOf(0, 2, 4, 7) })
            }
            questions.zipWithNext { previous, next ->
                assertNotEquals(previous.answer, next.answer)
                assertNotEquals(previous.tonicMidi, next.tonicMidi)
            }
        }
    }

    @Test
    fun `초급은 옆 음으로만 움직이고 중급은 도미솔 안에서 고급은 솔시레 안에서도 뛴다`() {
        val tonic = setOf(0, 2, 4, 7)
        val dominant = setOf(1, 4, 6)
        fun Pair<Int, Int>.isIn(triad: Set<Int>) = first in triad && second in triad

        questionsOf(EarTestLevel.BEGINNER).forEach { assertEquals(emptyList<Pair<Int, Int>>(), it.leaps) }
        questionsOf(EarTestLevel.INTERMEDIATE).forEach { question ->
            assertTrue(question.leaps.isNotEmpty() && question.leaps.all { it.isIn(tonic) })
        }
        questionsOf(EarTestLevel.ADVANCED).forEach { question ->
            assertTrue(question.leaps.any { it.isIn(tonic) } && question.leaps.any { it.isIn(dominant) })
            assertTrue(question.leaps.all { it.isIn(tonic) || it.isIn(dominant) })
        }
    }

    @Test
    fun `단조는 파와 솔샤프를 바로 잇지 않는다`() {
        val moves = questionsByTonality.getValue(Tonality.MINOR).values.flatten().flatMap { it.moves }

        assertTrue(moves.none { (from, to) -> setOf(from, to) == setOf(5, 6) })
        assertTrue(moves.any { (from, to) -> from == 6 && to == 7 })
    }

    @Test
    fun `초급은 첫 음을 알려 주고 음이 시작하는 다른 칸에만 찍을 수 있다`() {
        questionsOf(EarTestLevel.BEGINNER).forEach { question ->
            val first = question.answer.keys.min()
            assertEquals(mapOf(first to question.answer.getValue(first)), question.given)
            assertEquals(question.answer.keys - first, (0 until question.cellCount).filter(question::canPlaceAt).toSet())
        }
        (questionsOf(EarTestLevel.INTERMEDIATE) + questionsOf(EarTestLevel.ADVANCED)).forEach { question ->
            assertEquals(emptyMap<Int, Int>(), question.given)
            assertTrue((0 until question.cellCount).all(question::canPlaceAt))
        }
    }

    @Test
    fun `예비 박 한 마디 뒤에 정답과 똑같이 울리고 으뜸음부터 들으면 그 앞에 으뜸음이 울린다`() {
        questionLists.flatten().forEach { question ->
            listOf(question.sound, question.soundFromTonic).forEach { sound ->
                val countInBar = sound.countInBars.single()
                assertEquals(question.semitonesOf(question.answer), question.semitonesIn(sound, countInBar + 1))
                assertEquals(sound.score.msOf((countInBar + 1) * sound.score.ticksPerBar), sound.leadInMs)
                assertTrue("예비 박에는 음이 없다", sound.layerOf(isDrums = false).none { note ->
                    note.startTick < (countInBar + 1) * sound.score.ticksPerBar && note.endTick > countInBar * sound.score.ticksPerBar
                })
            }
            val tonicLeadIn = question.soundFromTonic.layerOf(isDrums = false)
                .filter { it.startTick < question.soundFromTonic.countInBars.single() * question.soundFromTonic.score.ticksPerBar }
            assertEquals(question.tonicMidi, tonicLeadIn.maxBy { it.startTick }.midi)
        }
    }

    @Test
    fun `하이햇은 예비 박부터 멜로디가 끝날 때까지 박마다 울린다`() {
        questionLists.map { it.first() }.forEach { question ->
            val sound = question.soundFromTonic
            val firstBeat = sound.countInBars.single() * MelodyDictationQuestion.BEATS_PER_BAR
            val beatCount = (1 + question.barCount) * MelodyDictationQuestion.BEATS_PER_BAR

            assertEquals(List(beatCount) { (firstBeat + it) * TICKS_PER_BEAT }, sound.layerOf(isDrums = true).map { it.startTick })
        }
    }

    @Test
    fun `풀이는 찍은 멜로디를 먼저 정답을 나중에 들려주고 저마다 예비 박이 앞선다`() {
        questionLists.forEach { questions ->
            val (question, other) = questions
            val sound = question.soundOfComparison(other.answer)

            assertEquals(listOf(0, 1 + question.barCount), sound.countInBars)
            assertEquals(
                listOf(question.semitonesOf(other.answer), question.semitonesOf(question.answer)),
                sound.countInBars.map { question.semitonesIn(sound, it + 1) },
            )
        }
    }
}
