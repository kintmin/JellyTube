package com.kintmin.presentation.ui.ear_training.arcade_run

import com.kintmin.domain.ear_training.model.ArcadeGame
import com.kintmin.domain.ear_training.model.ArcadeStage
import com.kintmin.domain.ear_training.model.Badge
import com.kintmin.domain.ear_training.model.SeaCreatureGrowth
import com.kintmin.domain.ear_training.rule.ArcadeRun
import com.kintmin.domain.ear_training.rule.GrowthTimeline
import com.kintmin.domain.ear_training.rule.arcadeStagesOf
import com.kintmin.domain.ear_training.rule.growthMillimeters
import com.kintmin.domain.ear_training.rule.mixedArcadeStages
import com.kintmin.presentation.ui.ear_training.common.AnswerMark
import com.kintmin.presentation.ui.ear_training.common.EarTestUiState.Sounding
import com.kintmin.presentation.ui.ear_training.common.MissedSound
import kotlin.random.Random

/**
 * [question] 은 묻고 있거나 방금 답한 문제이고, 소개하는 동안에는 견줄 소리를 들려주는 문제다. [playedChoice] 는 소개나
 * 풀이에서 지금이나 방금 들려준 보기의 자리다. [previousBest] 는 이 판을 시작하기 전의 최고 기록이다.
 * [previousGrowth] 는 이 판을 시작하기 전에 바다 생물이 자란 길이이고, 아직 읽지 못했으면 null 이다. [misses] 는 이 판에서 틀린
 * 문제이고, 앱이 종료됐다 열리면 그 뒤에 틀린 것만 있다. [playingMiss] 는 그 가운데 다시 듣고 있는 소리다. [newBadges] 는 이 판에서
 * 받은 뱃지이고, 판이 끝나야 있다.
 */
data class ArcadeRunUiState(
    val game: ArcadeGame?,
    val run: ArcadeRun,
    val stage: ArcadeStage,
    val question: ArcadeQuestion,
    val phase: Phase,
    val previousBest: Int = 0,
    val previousGrowth: SeaCreatureGrowth? = null,
    val misses: List<ArcadeMiss> = emptyList(),
    val playingMiss: MissedSound? = null,
    val newBadges: List<Badge> = emptyList(),
    val playedChoice: Int? = null,
    val sounding: Sounding? = null,
    val isPaused: Boolean = false,
) {
    val isCorrect: Boolean get() = question.isCorrect
    val isNewBest: Boolean get() = run.hitCount > previousBest

    /** 이 판에서 맞힌 것까지 더해 자란 길이. */
    val growth: SeaCreatureGrowth? get() = previousGrowth?.grownBy(run.growthMillimeters)

    val growthTimeline: GrowthTimeline? get() = GrowthTimeline.of(previousGrowth, growth, run.hitCount)

    /** 스테이지를 섞어 낼 때는 한 번씩만 들려준다. */
    val canListenAgain: Boolean get() = phase == Phase.ASKING && !run.isMixed

    /** 맞힌 문제는 풀이가 없어 곧바로 넘어간다. */
    val canSkip: Boolean get() = phase == Phase.INTRO || phase == Phase.GRADED && !isCorrect

    /** [asked] 의 보기 [index] 의 채점 표시. */
    fun markOf(asked: ArcadeQuestion.Choice, index: Int): AnswerMark = when {
        phase != Phase.GRADED -> AnswerMark.IDLE
        index == asked.question.answerIndex -> if (isCorrect) AnswerMark.HIT else AnswerMark.MISSED
        index == asked.chosen -> AnswerMark.WRONG
        else -> AnswerMark.IDLE
    }

    enum class Phase {
        /** 새 스테이지에서 무엇을 가려 들을지 알려 준다. */
        INTRO,
        ASKING,
        GRADED,
        OVER,
    }

    companion object {
        /** [random] 은 섞어서 한 판의 차례를 정한다. */
        fun of(game: ArcadeGame?, hitCount: Int = 0, missCount: Int = 0, random: Random = Random): ArcadeRunUiState {
            val run = ArcadeRun(if (game == null) mixedArcadeStages(random) else arcadeStagesOf(game), hitCount, missCount)
            val stage = run.nextStage()
            return ArcadeRunUiState(
                game = game,
                run = run,
                stage = stage,
                question = nextArcadeQuestion(stage, previous = null),
                phase = if (run.isOver) Phase.OVER else Phase.INTRO,
            )
        }
    }
}
