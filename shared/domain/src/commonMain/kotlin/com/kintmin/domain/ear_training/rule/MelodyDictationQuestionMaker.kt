package com.kintmin.domain.ear_training.rule

import com.kintmin.domain.ear_training.model.EarTestLevel
import com.kintmin.domain.ear_training.model.MelodyDictationQuestion
import com.kintmin.domain.ear_training.model.MelodyDictationQuestion.Companion.CELLS_PER_BAR
import com.kintmin.domain.ear_training.model.MelodyDictationQuestion.Companion.STEPS
import com.kintmin.domain.ear_training.model.Tonality
import kotlin.math.abs
import kotlin.random.Random

/** 박자를 알려 주면 음만 물으므로 음이 조금 더 많아도 된다. */
private val GIVEN_RHYTHM_NOTE_COUNT = 4..6
private val NOTE_COUNT_PER_BAR = 3..5

/** 옆 음으로 움직이거나 같은 음을 되풀이한다. 되풀이는 드물게 나온다. */
private val STEPWISE_MOVES = listOf(-1, -1, 0, 1, 1)
private const val LEAP_CHANCE = 0.4

private val TONIC_TRIAD = STEPS.filter { it.isTonicStep }

/** 딸림화음의 음이 놓인 칸. */
private val DOMINANT_TRIAD = listOf(1, 4, 6)

/** 단조에서 세 반음 벌어지는 파와 솔♯. 옆 칸이지만 뛰는 것으로 들린다. */
private val MINOR_WIDE_STEPS = setOf(5, 6)

/** 앞 문제 [previous] 와 멜로디도 으뜸음의 높이도 다른 다음 문제. */
fun nextMelodyDictationQuestion(
    level: EarTestLevel,
    tonality: Tonality,
    previous: MelodyDictationQuestion?,
    random: Random = Random,
): MelodyDictationQuestion = generateSequence { melodyDictationQuestion(level, tonality, previous?.tonicMidi, random) }
    .first { it.answer != previous?.answer }

private fun melodyDictationQuestion(
    level: EarTestLevel,
    tonality: Tonality,
    previousTonicMidi: Int?,
    random: Random,
): MelodyDictationQuestion {
    val isRhythmGiven = level == EarTestLevel.BEGINNER
    val barCount = if (level == EarTestLevel.ADVANCED) 2 else 1
    val cells = (0 until barCount).flatMap { bar ->
        eighthCells(if (isRhythmGiven) GIVEN_RHYTHM_NOTE_COUNT else NOTE_COUNT_PER_BAR, random).sorted().map { bar * CELLS_PER_BAR + it }
    }
    return MelodyDictationQuestion(
        tonality = tonality,
        tonicMidi = DO_RANGE.filter { it != previousTonicMidi }.random(random),
        barCount = barCount,
        answer = cells.zip(melodySteps(cells.size, tonality, level.leapTriads, random)).toMap(),
        isRhythmGiven = isRhythmGiven,
    )
}

/** 뛰어도 되는 화음. 아무 데로나 뛰면 화음으로 묶어 듣지 못하고 음마다 거리를 재게 된다. */
private val EarTestLevel.leapTriads: List<List<Int>>
    get() = when (this) {
        EarTestLevel.BEGINNER -> emptyList()
        EarTestLevel.INTERMEDIATE -> listOf(TONIC_TRIAD)
        EarTestLevel.ADVANCED -> listOf(TONIC_TRIAD, DOMINANT_TRIAD)
    }

/** 으뜸화음의 음에서 시작하고 끝나며, [triads] 마다 그 안에서 한 번은 뛴다. */
private fun melodySteps(size: Int, tonality: Tonality, triads: List<List<Int>>, random: Random): List<Int> = generateSequence {
    (1 until size).runningFold(TONIC_TRIAD.random(random)) { step, _ ->
        val leaps = triads.filter { step in it }.flatten().filter { abs(it - step) > 1 }
        if (leaps.isNotEmpty() && random.nextDouble() < LEAP_CHANCE) leaps.random(random) else step + STEPWISE_MOVES.random(random)
    }
}.first { steps ->
    val isSingable = tonality == Tonality.MAJOR || !steps.hasWideStep
    steps.all { it in STEPS } && steps.last().isTonicStep && isSingable && triads.all { triad ->
        steps.zipWithNext().any { (from, to) -> abs(to - from) > 1 && from in triad && to in triad }
    }
}

private val List<Int>.hasWideStep: Boolean get() = zipWithNext().any { (from, to) -> setOf(from, to) == MINOR_WIDE_STEPS }
