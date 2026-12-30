package com.kintmin.domain.ear_training.rule

import com.kintmin.domain.ear_training.model.AbsolutePitchVerdict
import com.kintmin.domain.ear_training.model.PitchQuestion
import com.kintmin.domain.ear_training.model.PitchTest
import com.kintmin.musictheory.Pitch.Companion.SEMITONES_PER_OCTAVE
import kotlin.random.Random

/** 열두 음을 한 번씩 낸다. */
const val ABSOLUTE_PITCH_QUESTION_COUNT = SEMITONES_PER_OCTAVE

/** 연구들이 절대 음감으로 가른 기준의 평균 77% 를 넘고, 절대 음감이 있는 사람들의 평균 86% 에 가까운 수. */
private const val LIKELY_COUNT = 10

/** 절대 음감이 없는 사람들의 평균 17% 를 우연히는 넘기 어려운 수. */
private const val PARTIAL_COUNT = 5

/** 열두 음을 한 번씩, 앞 음에서 한 옥타브 넘게 떨어뜨려 낸다. */
fun absolutePitchQuestions(random: Random = Random): List<PitchQuestion> =
    (0 until SEMITONES_PER_OCTAVE).shuffled(random)
        .fold(emptyList<Int>()) { midis, key -> midis + absoluteMidisAfter(midis.lastOrNull()).filter { it % SEMITONES_PER_OCTAVE == key }.random(random) }
        .map { PitchQuestion(PitchTest.ABSOLUTE_NOTE, doMidi = it - it % SEMITONES_PER_OCTAVE, midis = listOf(it)) }

fun absolutePitchVerdictOf(correctCount: Int): AbsolutePitchVerdict = when {
    correctCount >= LIKELY_COUNT -> AbsolutePitchVerdict.LIKELY
    correctCount >= PARTIAL_COUNT -> AbsolutePitchVerdict.PARTIAL
    else -> AbsolutePitchVerdict.UNLIKELY
}

/** 두 계이름 사이의 가까운 쪽 거리가 반음인지. 옥타브는 따지지 않아 시와 도도 반음이다. */
fun isSemitoneApart(one: Int, other: Int): Boolean = (one - other).mod(SEMITONES_PER_OCTAVE) in setOf(1, SEMITONES_PER_OCTAVE - 1)
