package com.kintmin.presentation.ui.ear_training.common

import com.kintmin.domain.ear_training.model.Tonality
import com.kintmin.musictheory.PitchName
import com.kintmin.presentation.extension.label
import com.kintmin.presentation.extension.symbol

internal val Tonality.label: String
    get() = when (this) {
        Tonality.MAJOR -> "장조"
        Tonality.MINOR -> "단조"
    }

private val Tonality.tonic: PitchName get() = PitchName.COMMON[tonicKey]

/** 으뜸음의 계이름. */
internal val Tonality.tonicName: String get() = tonic.label

/** 화음 이름의 보기로 드는 조. 으뜸음이 흰건반이고 조표가 없다. */
internal val Tonality.exampleKeyName: String get() = "${tonic.symbol}$label"

/** 건반 [key] 의 계이름. 음계의 음은 그 조에서 맡은 자리의 글자로 적어, 단조의 일곱째 음이 라♭이 아니라 솔♯이 된다. */
internal fun Tonality.nameOf(key: Int): String {
    val degree = (scale.degrees + leadingScale.degrees).firstOrNull { keyOf(it.semitones) == key }
    return (degree?.let { tonic + it } ?: PitchName.COMMON[key]).label
}
