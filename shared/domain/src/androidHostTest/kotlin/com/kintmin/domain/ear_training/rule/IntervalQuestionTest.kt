package com.kintmin.domain.ear_training.rule

import com.kintmin.domain.ear_training.model.EarInterval
import com.kintmin.domain.ear_training.model.EarTestLevel
import com.kintmin.domain.ear_training.model.EarTestPart
import com.kintmin.domain.ear_training.model.IntervalQuestion
import com.kintmin.domain.ear_training.model.IntervalQuestion.Playing
import com.kintmin.domain.melody_studio.model.MelodyNoteLayer
import com.kintmin.domain.melody_studio.model.MelodyScore
import com.kintmin.musictheory.Pitch.Companion.SEMITONES_PER_OCTAVE
import com.kintmin.musictheory.Scale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class IntervalQuestionTest {

    private fun questionsOf(level: EarTestLevel): List<IntervalQuestion> = Random(1).let { random ->
        generateSequence(nextIntervalQuestion(level, previous = null, random)) { nextIntervalQuestion(level, it, random) }
            .take(1_000)
            .toList()
    }

    /** 함께 시작하는 음끼리 묶은 것. */
    private val MelodyScore.heard: List<Set<Int>>
        get() = layers.flatMap { (it as MelodyNoteLayer).notes }
            .groupBy { it.startTick }
            .toList()
            .sortedBy { (startTick, _) -> startTick }
            .map { (_, notes) -> notes.map { it.midi }.toSet() }

    private fun IntervalQuestion.heard() = soundOf(EarTestPart.WHOLE, chosen = null).score.heard

    @Test
    fun `그 난이도의 음정이 모두 나오고 다른 음정은 나오지 않는다`() {
        EarTestLevel.entries.forEach { level ->
            assertEquals(level.intervals.toSet(), questionsOf(level).map { it.answer }.toSet())
        }
    }

    @Test
    fun `보기를 정해 주면 그 음정만 모두 나온다`() {
        val choices = listOf(EarInterval.MINOR_THIRD, EarInterval.MAJOR_SEVENTH)
        val random = Random(1)

        val answers = List(100) { nextIntervalQuestion(EarTestLevel.BEGINNER, previous = null, random, choices).answer }

        assertEquals(choices.toSet(), answers.toSet())
    }

    @Test
    fun `낮은 음은 문제마다 바뀌고 음정은 앞 문제와 같을 수 있다`() {
        val pairs = questionsOf(EarTestLevel.BEGINNER).zipWithNext()

        pairs.forEach { (previous, next) -> assertNotEquals(previous.lowMidi, next.lowMidi) }
        assertTrue(pairs.any { (previous, next) -> previous.answer == next.answer })
    }

    @Test
    fun `초급은 두 음이 차례로만 울리고 고급은 함께만 울린다`() {
        questionsOf(EarTestLevel.BEGINNER).forEach { question -> assertTrue(question.heard().all { it.size == 1 }) }
        questionsOf(EarTestLevel.ADVANCED).forEach { question -> assertTrue(question.heard().all { it.size == 2 }) }
    }

    @Test
    fun `중급은 올라가는 문제와 내려가는 문제가 섞이고 모두 함께 울리며 끝난다`() {
        val heard = questionsOf(EarTestLevel.INTERMEDIATE).map { it.heard() }

        assertEquals(setOf(true, false), heard.map { it[0].single() < it[1].single() }.toSet())
        assertTrue(heard.all { it.last().size == 2 })
    }

    @Test
    fun `풀이에서 음정을 얹는 조에는 두 음이 모두 들어 있다`() {
        EarInterval.entries.forEach { interval ->
            listOf(interval.lowFromDo, interval.lowFromDo + interval.semitones).forEach {
                assertTrue("$interval", it.mod(SEMITONES_PER_OCTAVE) in Scale.IONIAN.pitchClasses)
            }
        }
    }

    @Test
    fun `틀리면 고른 음정과 정답을 같은 낮은 음에서 이어 들려주고 맞히면 고른 음정을 붙이지 않는다`() {
        val question = IntervalQuestion(lowMidi = 60, answer = EarInterval.MAJOR_THIRD, playing = Playing.TOGETHER)

        val wrong = question.soundOf(EarTestPart.SOLUTION, chosen = EarInterval.PERFECT_FOURTH).score.heard
        val correct = question.soundOf(EarTestPart.SOLUTION, chosen = EarInterval.MAJOR_THIRD).score.heard

        assertEquals(listOf(setOf(60, 65), setOf(60, 64)), wrong.takeLast(2))
        assertEquals(wrong.dropLast(2), correct)
    }

    @Test
    fun `내려가는 문제를 틀리면 고른 음정과 정답이 같은 높은 음에서 내려간다`() {
        val question = IntervalQuestion(lowMidi = 60, answer = EarInterval.MAJOR_THIRD, playing = Playing.DOWN_THEN_TOGETHER)

        val wrong = question.soundOf(EarTestPart.SOLUTION, chosen = EarInterval.PERFECT_FIFTH).score.heard

        assertEquals(
            listOf(setOf(64), setOf(57), setOf(57, 64), setOf(64), setOf(60), setOf(60, 64)),
            wrong.takeLast(6),
        )
        assertEquals(wrong.takeLast(6).take(3), question.soundOfInterval(EarInterval.PERFECT_FIFTH).heard)
    }
}
