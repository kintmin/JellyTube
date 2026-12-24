package com.kintmin.domain.ear_training.rule

import com.kintmin.domain.ear_training.model.EarTestLevel
import com.kintmin.domain.ear_training.model.RhythmDrum
import com.kintmin.domain.ear_training.model.RhythmHit
import com.kintmin.domain.ear_training.model.RhythmQuestion
import com.kintmin.domain.ear_training.model.RhythmQuestion.Companion.BEATS
import kotlin.random.Random

private const val EIGHTHS = 2
private const val SIXTEENTHS = 4
private const val EIGHTH_CELLS = BEATS * EIGHTHS

private val BEGINNER_HIT_COUNT = 3..5
private val INTERMEDIATE_HIT_COUNT = 5..9
private val KICK_COUNT = 2..4

/** 한 박을 넷으로 나눴을 때 소리가 나는 칸. 곡에서 흔한 모양만 둔다. */
private val BEAT_SHAPES = listOf(
    emptyList(),
    listOf(0),
    listOf(2),
    listOf(0, 2),
    listOf(0, 3),
    listOf(0, 1),
    listOf(0, 2, 3),
    listOf(0, 1, 2),
    listOf(0, 1, 2, 3),
    listOf(1, 3),
    listOf(3),
)

/** 8분음표 칸으로 센 스네어의 자리. 둘째 박과 넷째 박을 치는 것과 거기서 조금 벗어난 것이다. */
private val SNARE_CELLS = listOf(
    listOf(2, 6),
    listOf(2, 6, 7),
    listOf(2, 5, 6),
    listOf(2, 5),
    listOf(3, 6),
    listOf(4),
)

/** 앞 문제 [previous] 와 다른 다음 문제. */
fun nextRhythmQuestion(level: EarTestLevel, previous: RhythmQuestion?, random: Random = Random): RhythmQuestion =
    generateSequence {
        when (level) {
            EarTestLevel.BEGINNER -> snareQuestion(EIGHTHS, beginnerCells(random))
            EarTestLevel.INTERMEDIATE -> snareQuestion(SIXTEENTHS, intermediateCells(random))
            EarTestLevel.ADVANCED -> grooveQuestion(random)
        }
    }.first { it != previous }

/** 킥은 폰 스피커에서 약해, 한 가지 소리로 물을 때는 스네어로 묻는다. */
private fun snareQuestion(cellsPerBeat: Int, cells: Collection<Int>) = RhythmQuestion(
    drums = listOf(RhythmDrum.SNARE),
    cellsPerBeat = cellsPerBeat,
    answer = cells.map { RhythmHit(RhythmDrum.SNARE, it) }.toSet(),
)

/** 박에 맞는 소리와 박 사이의 소리가 다 있어야 둘을 가려 듣는다. */
private fun beginnerCells(random: Random): List<Int> = generateSequence {
    (0 until EIGHTH_CELLS).shuffled(random).take(BEGINNER_HIT_COUNT.random(random))
}.first { cells -> cells.any { it % EIGHTHS == 0 } && cells.any { it % EIGHTHS != 0 } }

private fun intermediateCells(random: Random): List<Int> = generateSequence {
    (0 until BEATS).flatMap { beat -> BEAT_SHAPES.random(random).map { beat * SIXTEENTHS + it } }
}.first { cells -> cells.size in INTERMEDIATE_HIT_COUNT && cells.any { it % 2 != 0 } && cells.isSyncopated }

/** 박 사이에서 난 소리가 다음 박을 비우고 넘어간다. */
private val List<Int>.isSyncopated: Boolean
    get() = (1 until BEATS).any { beat ->
        val beatCell = beat * SIXTEENTHS
        beatCell !in this && any { it in beatCell - SIXTEENTHS + 1 until beatCell }
    }

private fun grooveQuestion(random: Random): RhythmQuestion {
    val snares = SNARE_CELLS.random(random)
    // 첫 박의 킥이 마디의 시작을 알린다.
    val kicks = listOf(0) + (1 until EIGHTH_CELLS).filter { it !in snares }.shuffled(random).take(KICK_COUNT.random(random) - 1)
    return RhythmQuestion(
        drums = RhythmDrum.entries,
        cellsPerBeat = EIGHTHS,
        answer = (snares.map { RhythmHit(RhythmDrum.SNARE, it) } + kicks.map { RhythmHit(RhythmDrum.KICK, it) }).toSet(),
    )
}
