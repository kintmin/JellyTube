package com.kintmin.domain.ear_training.rule

import com.kintmin.domain.ear_training.model.BassLineQuestion
import com.kintmin.domain.ear_training.model.ProgressionChord
import com.kintmin.domain.ear_training.model.ProgressionChord.FIVE
import com.kintmin.domain.ear_training.model.ProgressionChord.FIVE_INVERTED
import com.kintmin.domain.ear_training.model.ProgressionChord.FOUR
import com.kintmin.domain.ear_training.model.ProgressionChord.MINOR_KEY_FOUR
import com.kintmin.domain.ear_training.model.ProgressionChord.MINOR_KEY_ONE
import com.kintmin.domain.ear_training.model.ProgressionChord.MINOR_KEY_SEVEN
import com.kintmin.domain.ear_training.model.ProgressionChord.MINOR_KEY_SIX
import com.kintmin.domain.ear_training.model.ProgressionChord.MINOR_KEY_THREE
import com.kintmin.domain.ear_training.model.ProgressionChord.ONE
import com.kintmin.domain.ear_training.model.ProgressionChord.SIX
import com.kintmin.domain.ear_training.model.ProgressionChord.THREE
import com.kintmin.domain.ear_training.model.ProgressionChord.TWO
import com.kintmin.domain.ear_training.model.Tonality
import kotlin.random.Random

const val BASS_LINE_LENGTH = 4

/** 흔히 이어지는 화음. 으뜸음 바로 아래의 음만 딸림화음의 자리바꿈이고, 나머지는 베이스가 근음이다. */
private val Tonality.nextChords: Map<ProgressionChord, List<ProgressionChord>>
    get() = when (this) {
        Tonality.MAJOR -> mapOf(
            ONE to listOf(TWO, THREE, FOUR, FIVE, SIX, FIVE_INVERTED),
            TWO to listOf(FOUR, FIVE),
            THREE to listOf(FOUR, SIX),
            FOUR to listOf(ONE, TWO, FIVE),
            FIVE to listOf(ONE, FOUR, SIX),
            SIX to listOf(TWO, FOUR, FIVE, FIVE_INVERTED),
            FIVE_INVERTED to listOf(ONE, SIX),
        )

        Tonality.MINOR -> mapOf(
            MINOR_KEY_ONE to listOf(MINOR_KEY_THREE, MINOR_KEY_FOUR, FIVE, MINOR_KEY_SIX, MINOR_KEY_SEVEN, FIVE_INVERTED),
            MINOR_KEY_THREE to listOf(MINOR_KEY_FOUR, MINOR_KEY_SIX, MINOR_KEY_SEVEN),
            MINOR_KEY_FOUR to listOf(MINOR_KEY_ONE, FIVE, MINOR_KEY_SEVEN),
            FIVE to listOf(MINOR_KEY_ONE, MINOR_KEY_FOUR, MINOR_KEY_SIX),
            MINOR_KEY_SIX to listOf(MINOR_KEY_THREE, MINOR_KEY_FOUR, FIVE, MINOR_KEY_SEVEN),
            MINOR_KEY_SEVEN to listOf(MINOR_KEY_ONE, MINOR_KEY_THREE, MINOR_KEY_SIX),
            FIVE_INVERTED to listOf(MINOR_KEY_ONE),
        )
    }

private val Tonality.firstChords: List<ProgressionChord>
    get() = when (this) {
        Tonality.MAJOR -> listOf(ONE, TWO, FOUR, SIX)
        Tonality.MINOR -> listOf(MINOR_KEY_ONE, MINOR_KEY_FOUR, MINOR_KEY_SIX)
    }

/** 답으로 나오는 계이름. */
val Tonality.bassLineKeys: Set<Int> get() = nextChords.keys.map { keyOf(it.bass) }.toSet()

/** 앞 문제 [previous] 와 으뜸음의 높이도 움직임도 다른 다음 문제. */
fun nextBassLineQuestion(tonality: Tonality, previous: BassLineQuestion?, random: Random = Random): BassLineQuestion {
    val tonicMidi = DO_RANGE.filter { it != previous?.tonicMidi }.random(random)
    return generateSequence {
        BassLineQuestion(tonality, tonicMidi, voicingsOf(tonicMidi, randomChords(tonality, random).map { it.tones }))
    }.first { it.answer != previous?.answer }
}

private fun randomChords(tonality: Tonality, random: Random): List<ProgressionChord> =
    generateSequence(tonality.firstChords.random(random)) { tonality.nextChords.getValue(it).random(random) }
        .take(BASS_LINE_LENGTH)
        .toList()
