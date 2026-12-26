package com.kintmin.domain.ear_training.rule

import com.kintmin.domain.ear_training.model.EarInterval
import com.kintmin.domain.ear_training.model.EarTestLevel
import com.kintmin.domain.ear_training.model.IntervalQuestion
import com.kintmin.domain.ear_training.model.IntervalQuestion.Playing
import kotlin.random.Random

val EarTestLevel.intervals: List<EarInterval>
    get() = EarInterval.entries.filter { it.level <= this }

private val EarTestLevel.playings: List<Playing>
    get() = when (this) {
        EarTestLevel.BEGINNER -> listOf(Playing.UP_AND_DOWN)
        EarTestLevel.INTERMEDIATE -> listOf(Playing.UP_THEN_TOGETHER, Playing.DOWN_THEN_TOGETHER)
        EarTestLevel.ADVANCED -> listOf(Playing.TOGETHER)
    }

/** 앞 문제 [previous] 와 낮은 음이 다른 다음 문제. 답은 [choices] 에서만 나온다. */
fun nextIntervalQuestion(
    level: EarTestLevel,
    previous: IntervalQuestion?,
    random: Random = Random,
    choices: List<EarInterval> = level.intervals,
) = IntervalQuestion(
    lowMidi = DO_RANGE.filter { it != previous?.lowMidi }.random(random),
    answer = choices.random(random),
    playing = level.playings.random(random),
)
