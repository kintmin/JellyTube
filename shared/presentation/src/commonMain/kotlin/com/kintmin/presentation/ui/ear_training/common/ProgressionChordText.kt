package com.kintmin.presentation.ui.ear_training.common

import com.kintmin.domain.ear_training.model.ProgressionChord
import com.kintmin.domain.ear_training.model.Tonality
import com.kintmin.musictheory.Pitch.Companion.SEMITONES_PER_OCTAVE
import com.kintmin.musictheory.PitchName
import com.kintmin.presentation.extension.symbol
import com.kintmin.presentation.extension.symbolFrom

/** 로마 숫자에 C장조나 A단조에서의 이름을 붙인다. */
internal fun ProgressionChord.textIn(tonality: Tonality): ChoiceText {
    val rootName = PitchName.COMMON[tonality.keyOf(root)]
    val bassName = kind.voicing.first { (root + it.semitones - bass) % SEMITONES_PER_OCTAVE == 0 }.let { rootName + it }
    val inversion = if (bass == root) "" else "/${bassName.symbol}"
    return ChoiceText(name = numeral, detail = kind.symbolFrom(rootName) + inversion, spoken = spokenNumeral)
}

private val ProgressionChord.numeral: String
    get() = when (this) {
        ProgressionChord.ONE -> "I"
        ProgressionChord.TWO -> "ii"
        ProgressionChord.THREE -> "iii"
        ProgressionChord.FOUR -> "IV"
        ProgressionChord.FIVE -> "V"
        ProgressionChord.SIX -> "vi"
        ProgressionChord.ONE_INVERTED -> "I6"
        ProgressionChord.FIVE_INVERTED -> "V6"
        ProgressionChord.TWO_SEVENTH -> "ii7"
        ProgressionChord.FIVE_SEVENTH -> "V7"
        ProgressionChord.FIVE_OF_FIVE -> "V7/V"
        ProgressionChord.FIVE_OF_SIX -> "V7/vi"
        ProgressionChord.MINOR_KEY_ONE -> "i"
        ProgressionChord.MINOR_KEY_THREE -> "III"
        ProgressionChord.MINOR_KEY_FOUR -> "iv"
        ProgressionChord.MINOR_KEY_SIX -> "VI"
        ProgressionChord.MINOR_KEY_SEVEN -> "VII"
        ProgressionChord.MINOR_KEY_ONE_INVERTED -> "i6"
        ProgressionChord.MINOR_KEY_TWO_SEVENTH -> "iiø7"
    }

private val ProgressionChord.spokenNumeral: String
    get() = when (this) {
        ProgressionChord.ONE -> "1도"
        ProgressionChord.TWO -> "2도 단화음"
        ProgressionChord.THREE -> "3도 단화음"
        ProgressionChord.FOUR -> "4도"
        ProgressionChord.FIVE -> "5도"
        ProgressionChord.SIX -> "6도 단화음"
        ProgressionChord.ONE_INVERTED -> "1도 첫째 자리바꿈"
        ProgressionChord.FIVE_INVERTED -> "5도 첫째 자리바꿈"
        ProgressionChord.TWO_SEVENTH -> "2도 7화음"
        ProgressionChord.FIVE_SEVENTH -> "5도 7화음"
        ProgressionChord.FIVE_OF_FIVE -> "5도로 가는 속7화음"
        ProgressionChord.FIVE_OF_SIX -> "6도로 가는 속7화음"
        ProgressionChord.MINOR_KEY_ONE -> "1도 단화음"
        ProgressionChord.MINOR_KEY_THREE -> "3도 장화음"
        ProgressionChord.MINOR_KEY_FOUR -> "4도 단화음"
        ProgressionChord.MINOR_KEY_SIX -> "6도 장화음"
        ProgressionChord.MINOR_KEY_SEVEN -> "7도 장화음"
        ProgressionChord.MINOR_KEY_ONE_INVERTED -> "1도 단화음 첫째 자리바꿈"
        ProgressionChord.MINOR_KEY_TWO_SEVENTH -> "2도 반감7화음"
    }
