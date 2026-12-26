package com.kintmin.domain.ear_training.rule

import com.kintmin.domain.ear_training.model.ArcadeStage
import kotlin.random.Random

/** 아케이드 한 판. [stages] 를 차례로 지나고, 다 지나면 그 스테이지들을 섞어 낸다. */
data class ArcadeRun(val stages: List<ArcadeStage>, val hitCount: Int = 0, val missCount: Int = 0) {

    private val answeredCount: Int get() = hitCount + missCount

    val livesLeft: Int get() = LIVES - missCount
    val isOver: Boolean get() = livesLeft == 0

    /** 다음 문제부터, 또는 이미 스테이지를 섞어 내고 있는지. */
    val isMixed: Boolean get() = answeredCount >= stages.size * QUESTIONS_PER_STAGE

    /** 다음 문제가 새 스테이지나 섞어 내기의 처음인지. */
    val startsStage: Boolean
        get() = answeredCount % QUESTIONS_PER_STAGE == 0 && answeredCount <= stages.size * QUESTIONS_PER_STAGE

    /** 다음 문제가 스테이지의 몇 번째인지. 1부터 센다. */
    val questionNumber: Int get() = answeredCount % QUESTIONS_PER_STAGE + 1

    /** 다음 문제를 낼 스테이지. 섞어 낼 때는 앞 문제의 으뜸음을 이어 쓸 수 없다. */
    fun nextStage(random: Random = Random): ArcadeStage =
        if (isMixed) stages.random(random).copy(keepsTonic = false) else stages[answeredCount / QUESTIONS_PER_STAGE]

    fun answered(isCorrect: Boolean): ArcadeRun =
        if (isCorrect) copy(hitCount = hitCount + 1) else copy(missCount = missCount + 1)

    companion object {
        const val QUESTIONS_PER_STAGE = 5
        const val LIVES = 3
    }
}
