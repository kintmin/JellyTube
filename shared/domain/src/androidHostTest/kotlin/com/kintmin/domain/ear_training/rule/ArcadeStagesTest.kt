package com.kintmin.domain.ear_training.rule

import com.kintmin.domain.ear_training.model.ArcadeGame
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class ArcadeStagesTest {

    private val stagesOfGames = ArcadeGame.entries.flatMap(::arcadeStagesOf)
    private val mixes = List(200) { mixedArcadeStages(Random(it)) }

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
        stagesOfGames.forEach { stage ->
            val asked = stage.questions.choiceNames
            if (asked == null) {
                assertEquals(stage.lesson.questions, stage.questions)
            } else {
                assertTrue("$stage", stage.lesson.questions.choiceNames!!.containsAll(asked))
            }
        }
    }

    @Test
    fun `섞어서 한 판은 판마다 다른 게임으로 시작하고 모든 스테이지를 한 번씩 지난다`() {
        assertTrue(mixes.map { it.first().game }.distinct().size > 1)
        mixes.forEach { stages ->
            assertEquals(stagesOfGames.size, stages.size)
            assertEquals(stagesOfGames.toSet(), stages.toSet())
        }
    }

    @Test
    fun `섞어서 한 판은 그 게임의 가장 쉬운 스테이지로 시작하고 같은 게임이 잇따르지 않는다`() {
        mixes.forEach { stages ->
            assertEquals(arcadeStagesOf(stages.first().game).first(), stages.first())
            assertTrue("$stages", stages.zipWithNext().none { (stage, next) -> stage.game == next.game })
        }
    }
}
