package com.kintmin.domain.ear_training.rule

import com.kintmin.domain.ear_training.model.ArcadeGame
import com.kintmin.domain.ear_training.model.LessonQuestions
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ArcadeStagesTest {

    @Test
    fun `게임마다 스테이지가 있고 답은 같은 게임의 과에 남는다`() {
        ArcadeGame.entries.forEach { game ->
            val stages = arcadeStagesOf(game)

            assertTrue("$game", stages.isNotEmpty())
            stages.forEach { assertEquals(game, it.lesson.questions.game) }
        }
    }

    @Test
    fun `스테이지가 묻는 것은 모두 답이 남을 과에서 배우는 것이다`() {
        arcadeStagesOf(game = null).forEach { stage ->
            assertTrue("$stage", stage.lesson.questions.answers.containsAll(stage.questions.answers))
        }
    }

    private val LessonQuestions.answers: Set<Any>
        get() = when (this) {
            is LessonQuestions.ChordKinds -> choices.toSet()
            is LessonQuestions.Intervals -> choices.toSet()
            is LessonQuestions.Cadences -> level.cadences.toSet()
            is LessonQuestions.ThreeChordCadences -> choices.toSet()
            is LessonQuestions.MelodyVariations -> choices.toSet()
            is LessonQuestions.Meters -> choices.toSet()
            is LessonQuestions.Pitches -> test.keysIn(tonality)
            is LessonQuestions.MelodyChords -> level.melodyChordAnswers.toSet()
            is LessonQuestions.BassLines,
            is LessonQuestions.Progressions,
            is LessonQuestions.Rhythms,
            is LessonQuestions.MelodyDictations,
            -> error("아케이드에서 묻지 않는다")
        }
}
