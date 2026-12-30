package com.kintmin.domain.ear_training.rule

import com.kintmin.domain.ear_training.model.Cadence
import com.kintmin.domain.ear_training.model.EarInterval
import com.kintmin.domain.ear_training.model.EarLesson
import com.kintmin.domain.ear_training.model.Meter
import com.kintmin.domain.ear_training.model.TrainingTask
import com.kintmin.musictheory.ChordKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LessonChoicesTest {

    private fun pairsOf(lesson: EarLesson) = lesson.introductoryPairs.map { it.toSet() }.toSet()

    @Test
    fun `새 소리마다 견줄 짝이 있고 짝은 모두 그 과의 보기다`() {
        val introducing = EarLesson.entries.filter { it.introductoryPairs.isNotEmpty() }
        assertTrue(introducing.isNotEmpty())

        introducing.forEach { lesson ->
            val names = lesson.questions.choiceNames!!

            assertTrue("$lesson", lesson.introductoryPairs.flatten().containsAll(lesson.newChoiceNames))
            lesson.introductoryPairs.forEach { pair ->
                assertEquals("$lesson", 2, pair.distinct().size)
                assertTrue("$lesson", names.containsAll(pair) && pair.any { it in lesson.newChoiceNames })
            }
        }
    }

    @Test
    fun `새 소리는 가장 비슷한 것과 견준다`() {
        assertEquals(setOf(setOf(EarInterval.MAJOR_THIRD.name, EarInterval.PERFECT_FIFTH.name)), pairsOf(EarLesson.INTERVAL_FIFTH))
        assertEquals(setOf(setOf(Meter.THREE.name, Meter.SIX_EIGHT.name)), pairsOf(EarLesson.METER_SIX_EIGHT))
        assertEquals(setOf(setOf(ChordKind.MAJOR.name, ChordKind.DOMINANT_7.name)), pairsOf(EarLesson.CHORD_DOMINANT_SEVENTH))
        assertEquals(
            setOf(
                setOf(ChordKind.MINOR.name, ChordKind.DIMINISHED.name),
                setOf(ChordKind.MAJOR.name, ChordKind.AUGMENTED.name),
            ),
            pairsOf(EarLesson.CHORD_DIMINISHED_AUGMENTED),
        )
        assertEquals(setOf(setOf(Cadence.AUTHENTIC.name, Cadence.DECEPTIVE.name)), pairsOf(EarLesson.CADENCE_DECEPTIVE))
    }

    @Test
    fun `모든 과의 첫 문제부터 무엇을 물을지 정해진다`() {
        EarLesson.entries.forEach { TrainingRun(TrainingTask.Lesson(it)).nextQuestions }
    }

    @Test
    fun `보기가 둘뿐이거나 새 보기가 없는 과는 둘 중에 고르기가 없다`() {
        listOf(
            EarLesson.INTERVAL_THIRD,
            EarLesson.INTERVAL_TOGETHER,
            EarLesson.DEGREE_MINOR,
            EarLesson.DICTATION_STEP,
            EarLesson.CADENCE_MINOR,
        ).forEach {
            assertEquals("$it", emptyList<List<String>>(), it.introductoryPairs)
        }
    }
}
