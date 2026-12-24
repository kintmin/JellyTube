package com.kintmin.domain.ear_training.rule

import com.kintmin.domain.ear_training.model.Cadence
import com.kintmin.domain.ear_training.model.CadencePhrase
import com.kintmin.domain.ear_training.model.CadenceQuestion
import com.kintmin.domain.ear_training.model.EarTestLevel
import com.kintmin.domain.ear_training.model.ProgressionChord
import com.kintmin.domain.ear_training.model.ProgressionChord.FIVE
import com.kintmin.domain.ear_training.model.ProgressionChord.FOUR
import com.kintmin.domain.ear_training.model.ProgressionChord.ONE
import com.kintmin.domain.ear_training.model.ProgressionChord.SIX
import com.kintmin.domain.ear_training.model.ProgressionChord.THREE
import com.kintmin.domain.ear_training.model.ProgressionChord.TWO
import kotlin.random.Random

private const val MI = 4
private const val SOL = 7

/** 어떤 끝맺음이든 이어질 수 있는 앞부분. 한 끝맺음에만 어울리는 것을 넣으면 끝을 듣지 않고도 맞힌다. */
private val OPENINGS = listOf(
    listOf(ONE, FOUR, ONE),
    listOf(ONE, FIVE, ONE),
    listOf(ONE, FOUR, TWO),
    listOf(ONE, SIX, TWO),
    listOf(ONE, FIVE, SIX),
    listOf(ONE, THREE, SIX),
)

val EarTestLevel.cadences: List<Cadence>
    get() = Cadence.entries.filter { it.level <= this }

/** 앞 문제 [previous] 와 도의 높이가 다른 다음 문제. 끝맺음까지 다르게 하면 둘 중 하나를 고르는 초급은 듣지 않고도 맞힌다. */
fun nextCadenceQuestion(level: EarTestLevel, previous: CadenceQuestion?, random: Random = Random): CadenceQuestion {
    val doMidi = DO_RANGE.filter { it != previous?.doMidi }.random(random)
    val opening = OPENINGS.random(random)
    val beforeHalf = listOf(TWO, FOUR).filter { it != opening.last() }.random(random)
    val startsHigh = random.nextBoolean()
    // 가장 높은 끝음이 한 끝맺음에서만 나오면 그 음만 외워 맞힌다. 초급은 도로 돌아오는 끝도 반마침과 같은 음으로 끝낸다.
    val tonicTop = if (level == EarTestLevel.BEGINNER) SOL else listOf(MI, SOL).random(random)
    return CadenceQuestion(
        doMidi = doMidi,
        answer = level.cadences.random(random),
        phrases = Cadence.entries.associateWith { cadence ->
            val chords = opening + cadence.chords(beforeHalf)
            val lastTop = when (cadence) {
                Cadence.AUTHENTIC, Cadence.PLAGAL -> tonicTop
                Cadence.HALF -> SOL
                Cadence.DECEPTIVE -> MI
            }
            CadencePhrase(chords, voicingsOf(doMidi, chords.map { it.tones }, startsHigh, lastTop))
        },
    )
}

private fun Cadence.chords(beforeHalf: ProgressionChord): List<ProgressionChord> = when (this) {
    Cadence.AUTHENTIC -> listOf(FIVE, ONE)
    Cadence.HALF -> listOf(beforeHalf, FIVE)
    Cadence.DECEPTIVE -> listOf(FIVE, SIX)
    Cadence.PLAGAL -> listOf(FOUR, ONE)
}
