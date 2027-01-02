package com.kintmin.domain.ear_training.rule

import com.kintmin.domain.ear_training.rule.ArcadeRun.Companion.LIVES
import com.kintmin.domain.ear_training.rule.ArcadeRun.Companion.QUESTIONS_PER_STAGE
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class ArcadeRunTest {

    private val stages = mixedArcadeStages(Random(0))

    /** [count] 문제를 답했고 그 가운데 처음 [misses] 개를 틀린 판. */
    private fun runAfter(count: Int, misses: Int = 0): ArcadeRun =
        (0 until count).fold(ArcadeRun(stages)) { run, index -> run.answered(isCorrect = index >= misses) }

    @Test
    fun `맞혔든 틀렸든 정해진 수를 물으면 다음 스테이지로 간다`() {
        stages.forEachIndexed { index, stage ->
            repeat(QUESTIONS_PER_STAGE) { asked ->
                val run = runAfter(count = index * QUESTIONS_PER_STAGE + asked, misses = LIVES - 1)

                assertEquals(stage, run.nextStage())
                assertEquals(asked == 0, run.startsStage)
                assertFalse(run.isMixed)
            }
        }
    }

    @Test
    fun `스테이지를 다 지나면 지나온 것을 모두 섞어 내고 으뜸음을 이어 쓰지 않는다`() {
        val run = runAfter(count = stages.size * QUESTIONS_PER_STAGE)
        val random = Random(1)

        assertTrue(run.isMixed)
        assertTrue(run.startsStage)
        assertEquals(stages.map { it.copy(keepsTonic = false) }.toSet(), List(2_000) { run.nextStage(random) }.toSet())
    }

    @Test
    fun `섞어 내기 시작한 뒤에는 몇 문제를 더 풀어도 새 스테이지로 치지 않는다`() {
        val run = runAfter(count = stages.size * QUESTIONS_PER_STAGE)

        val later = generateSequence(run.answered(isCorrect = true)) { it.answered(isCorrect = true) }.take(QUESTIONS_PER_STAGE * 2)
        assertTrue(later.all { it.isMixed && !it.startsStage })
    }

    @Test
    fun `틀릴 때마다 하나씩 잃고 다 잃으면 끝나며 맞힌 수는 그대로다`() {
        val started = runAfter(count = 4)
        val runs = generateSequence(started) { it.answered(isCorrect = false) }.take(LIVES + 1).toList()

        assertEquals((LIVES downTo 0).toList(), runs.map { it.livesLeft })
        assertEquals(List(LIVES) { false } + true, runs.map { it.isOver })
        assertEquals(started.hitCount, runs.last().hitCount)
    }
}
