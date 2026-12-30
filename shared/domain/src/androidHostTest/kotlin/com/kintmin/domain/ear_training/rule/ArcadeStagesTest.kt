package com.kintmin.domain.ear_training.rule

import com.kintmin.domain.ear_training.model.ArcadeGame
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
            val asked = stage.questions.choiceNames
            if (asked == null) {
                assertEquals(stage.lesson.questions, stage.questions)
            } else {
                assertTrue("$stage", stage.lesson.questions.choiceNames!!.containsAll(asked))
            }
        }
    }
}
