package com.kintmin.domain.ear_training.rule

import com.kintmin.domain.ear_training.model.EarTestLevel
import com.kintmin.domain.ear_training.model.ProgressionChord
import com.kintmin.domain.ear_training.model.ProgressionQuestion
import com.kintmin.domain.melody_studio.model.MelodyNoteLayer
import com.kintmin.musictheory.Interval
import com.kintmin.musictheory.Pitch.Companion.SEMITONES_PER_OCTAVE
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.random.Random

class ProgressionQuestionTest {

    private val questions: Map<EarTestLevel, List<ProgressionQuestion>> = EarTestLevel.entries.associateWith { level ->
        val random = Random(1)
        generateSequence(nextProgressionQuestion(level, previous = null, random)) { nextProgressionQuestion(level, it, random) }
            .take(1_000)
            .toList()
    }

    private val ProgressionChord.pitchClasses: Set<Int>
        get() = kind.pitchClasses.map { (root + it) % SEMITONES_PER_OCTAVE }.toSet()

    private fun ProgressionQuestion.midisOf(chord: ProgressionChord): List<Int> =
        (soundOfChord(chord).layers.single() as MelodyNoteLayer).notes.map { it.midi }

    @Test
    fun `그 난이도의 화음이 모두 나오고 다른 화음은 나오지 않는다`() {
        questions.forEach { (level, questions) ->
            assertTrue(questions.all { it.answer.size == PROGRESSION_LENGTH })
            assertEquals(level.progressionChords.toSet(), questions.flatMap { it.answer }.toSet())
        }
    }

    @Test
    fun `문제마다 그 난이도에서 새로 나온 화음이 든다`() {
        questions.forEach { (level, questions) ->
            assertTrue(questions.all { question -> question.answer.any { it.level == level } })
        }
    }

    @Test
    fun `맨 아래 음과 구성음이 모두 같은 화음은 없다`() {
        val sounds = ProgressionChord.entries.map { it.bass to it.pitchClasses }

        assertEquals(sounds.size, sounds.toSet().size)
    }

    @Test
    fun `정답 화음의 구성음만 빠짐없이 울리고 베이스는 위의 음들과 뚜렷이 떨어진다`() {
        questions.values.flatten().forEach { question ->
            question.voicings.zip(question.answer) { midis, chord ->
                val classes = midis.map { (it - question.doMidi).mod(SEMITONES_PER_OCTAVE) }
                assertEquals(chord.bass, classes.first())
                assertEquals(chord.pitchClasses, classes.toSet())
                assertTrue("$question", midis.drop(1).all { it - midis.first() > Interval.PERFECT_FOURTH.semitones })
            }
        }
    }

    @Test
    fun `7화음과 3화음은 같은 수의 음으로 울린다`() {
        assertEquals(1, questions.values.flatten().flatMap { it.voicings }.map { it.size }.toSet().size)
    }

    @Test
    fun `문제마다 도의 높이와 진행이 바뀐다`() {
        questions.values.forEach { questions ->
            questions.zipWithNext { previous, next ->
                assertNotEquals(previous.doMidi, next.doMidi)
                assertNotEquals(previous.answer, next.answer)
            }
        }
    }

    @Test
    fun `채점한 뒤 정답인 화음은 문제에서 울린 그대로 들린다`() {
        questions.values.flatten().forEach { question ->
            question.answer.distinct().forEach { chord ->
                assertEquals(question.voicings[question.answer.indexOf(chord)], question.midisOf(chord))
            }
        }
    }

    @Test
    fun `채점한 뒤 시가 맨 아래인 화음은 문제에서 울린 도의 바로 아래에서 들린다`() {
        val chord = ProgressionChord.FIVE_INVERTED
        val withDo = questions.getValue(EarTestLevel.ADVANCED).filter { ProgressionChord.ONE in it.answer && chord !in it.answer }

        assertTrue(withDo.isNotEmpty())
        withDo.forEach { question ->
            val doBass = question.voicings[question.answer.indexOf(ProgressionChord.ONE)].first()
            assertEquals("$question", 1, abs(doBass - question.midisOf(chord).first()))
        }
    }
}
