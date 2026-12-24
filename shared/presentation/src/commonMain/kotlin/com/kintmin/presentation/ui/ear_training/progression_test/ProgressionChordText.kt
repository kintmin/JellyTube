package com.kintmin.presentation.ui.ear_training.progression_test

import com.kintmin.domain.ear_training.model.ProgressionChord
import com.kintmin.musictheory.PitchName
import com.kintmin.presentation.extension.symbol
import com.kintmin.presentation.extension.symbolFrom
import com.kintmin.presentation.ui.ear_training.common.ChoiceText

/** 로마 숫자에 C장조에서의 이름을 붙인다. */
internal val ProgressionChord.text: ChoiceText
    get() = when (this) {
        ProgressionChord.ONE -> textOf("I", spoken = "1도")
        ProgressionChord.TWO -> textOf("ii", spoken = "2도 단화음")
        ProgressionChord.THREE -> textOf("iii", spoken = "3도 단화음")
        ProgressionChord.FOUR -> textOf("IV", spoken = "4도")
        ProgressionChord.FIVE -> textOf("V", spoken = "5도")
        ProgressionChord.SIX -> textOf("vi", spoken = "6도 단화음")
        ProgressionChord.ONE_INVERTED -> textOf("I6", spoken = "1도 첫째 자리바꿈")
        ProgressionChord.FIVE_INVERTED -> textOf("V6", spoken = "5도 첫째 자리바꿈")
        ProgressionChord.TWO_SEVENTH -> textOf("ii7", spoken = "2도 7화음")
        ProgressionChord.FIVE_SEVENTH -> textOf("V7", spoken = "5도 7화음")
        ProgressionChord.FIVE_OF_FIVE -> textOf("V7/V", spoken = "5도로 가는 속7화음")
        ProgressionChord.FIVE_OF_SIX -> textOf("V7/vi", spoken = "6도로 가는 속7화음")
    }

private fun ProgressionChord.textOf(name: String, spoken: String): ChoiceText {
    val inversion = if (bass == root) "" else "/${PitchName.COMMON[bass].symbol}"
    return ChoiceText(name = name, detail = kind.symbolFrom(PitchName.COMMON[root]) + inversion, spoken = spoken)
}
