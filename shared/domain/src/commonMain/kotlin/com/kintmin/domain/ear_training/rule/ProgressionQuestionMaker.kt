package com.kintmin.domain.ear_training.rule

import com.kintmin.domain.ear_training.model.EarTestLevel
import com.kintmin.domain.ear_training.model.ProgressionChord
import com.kintmin.domain.ear_training.model.ProgressionChord.FIVE
import com.kintmin.domain.ear_training.model.ProgressionChord.FIVE_INVERTED
import com.kintmin.domain.ear_training.model.ProgressionChord.FIVE_OF_FIVE
import com.kintmin.domain.ear_training.model.ProgressionChord.FIVE_OF_SIX
import com.kintmin.domain.ear_training.model.ProgressionChord.FIVE_SEVENTH
import com.kintmin.domain.ear_training.model.ProgressionChord.FOUR
import com.kintmin.domain.ear_training.model.ProgressionChord.ONE
import com.kintmin.domain.ear_training.model.ProgressionChord.ONE_INVERTED
import com.kintmin.domain.ear_training.model.ProgressionChord.SIX
import com.kintmin.domain.ear_training.model.ProgressionChord.THREE
import com.kintmin.domain.ear_training.model.ProgressionChord.TWO
import com.kintmin.domain.ear_training.model.ProgressionChord.TWO_SEVENTH
import com.kintmin.domain.ear_training.model.ProgressionQuestion
import com.kintmin.musictheory.Pitch.Companion.SEMITONES_PER_OCTAVE
import kotlin.random.Random

const val PROGRESSION_LENGTH = 4

/** 장조에서 흔히 이어지는 화음. 난이도에 없는 화음은 빼고 쓴다. */
private val NEXT_CHORDS = mapOf(
    ONE to listOf(TWO, THREE, FOUR, FIVE, SIX, ONE_INVERTED, FIVE_INVERTED, TWO_SEVENTH, FIVE_OF_FIVE, FIVE_OF_SIX),
    TWO to listOf(FOUR, FIVE, FIVE_SEVENTH),
    THREE to listOf(FOUR, SIX),
    FOUR to listOf(ONE, TWO, FIVE, ONE_INVERTED, FIVE_SEVENTH, FIVE_OF_FIVE),
    FIVE to listOf(ONE, FOUR, SIX, ONE_INVERTED, FIVE_OF_SIX),
    SIX to listOf(TWO, FOUR, FIVE, FIVE_INVERTED, TWO_SEVENTH, FIVE_OF_FIVE),
    ONE_INVERTED to listOf(FOUR, TWO_SEVENTH),
    FIVE_INVERTED to listOf(ONE, SIX),
    TWO_SEVENTH to listOf(FIVE, FIVE_SEVENTH),
    FIVE_SEVENTH to listOf(ONE, SIX),
    FIVE_OF_FIVE to listOf(FIVE, FIVE_SEVENTH),
    FIVE_OF_SIX to listOf(FOUR, SIX),
)
private val FIRST_CHORDS = listOf(ONE, TWO, FOUR, SIX)

val EarTestLevel.progressionChords: List<ProgressionChord>
    get() = ProgressionChord.entries.filter { it.level <= this }

/** 앞 문제 [previous] 와 도의 높이도 진행도 다르고, [level] 에서 새로 나온 화음이 든 다음 문제. */
fun nextProgressionQuestion(level: EarTestLevel, previous: ProgressionQuestion?, random: Random = Random): ProgressionQuestion {
    val doMidi = DO_RANGE.filter { it != previous?.doMidi }.random(random)
    val answer = generateSequence { randomProgression(level, random) }
        .first { chords -> chords != previous?.answer && chords.any { it.level == level } }
    return ProgressionQuestion(doMidi, answer, voicingsOf(doMidi, answer.map { it.tones }))
}

private fun randomProgression(level: EarTestLevel, random: Random): List<ProgressionChord> {
    val chords = level.progressionChords
    return generateSequence(FIRST_CHORDS.filter { it in chords }.random(random)) { chord ->
        NEXT_CHORDS.getValue(chord).filter { it in chords }.random(random)
    }.take(PROGRESSION_LENGTH).toList()
}

/** 7화음은 베이스가 내는 근음을 위에서 뺀다. 위는 늘 세 음이라 소리의 두께로 7화음을 알아챌 수 없다. */
internal val ProgressionChord.tones: ChordTones
    get() = ChordTones(bass = bass, upper = kind.voicing.takeLast(3).map { (root + it.semitones) % SEMITONES_PER_OCTAVE })
