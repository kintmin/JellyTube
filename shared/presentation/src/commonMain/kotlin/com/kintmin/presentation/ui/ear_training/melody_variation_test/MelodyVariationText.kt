package com.kintmin.presentation.ui.ear_training.melody_variation_test

import com.kintmin.domain.ear_training.model.MelodyVariation
import com.kintmin.domain.ear_training.model.MelodyVariationQuestion
import com.kintmin.presentation.ui.ear_training.common.ChoiceText
import kotlin.math.abs

internal val MelodyVariation.text: ChoiceText
    get() = when (this) {
        MelodyVariation.SAME -> ChoiceText(name = "그대로", detail = "똑같이 되풀이")
        MelodyVariation.MOVED -> ChoiceText(name = "옮김", detail = "통째로 높낮이만")
        MelodyVariation.ENDING -> ChoiceText(name = "끝 바꿈", detail = "마지막 음이 다름")
        MelodyVariation.RHYTHM -> ChoiceText(name = "리듬 바꿈", detail = "길고 짧음이 다름")
        MelodyVariation.INVERTED -> ChoiceText(name = "뒤집음", detail = "오르내림이 반대")
        MelodyVariation.STRETCHED -> ChoiceText(name = "늘임", detail = "두 배로 길게")
    }

/** 채점한 뒤 보여 줄 까닭. */
internal val MelodyVariationQuestion.explanation: String get() = answer.sorted().joinToString("\n") { explanationOf(it) }

private fun MelodyVariationQuestion.explanationOf(variation: MelodyVariation): String = when (variation) {
    MelodyVariation.SAME -> "두 멜로디가 똑같습니다."
    MelodyVariation.MOVED -> "옮김: 모양은 두고 음계를 따라 ${abs(shift)}칸 ${if (shift > 0) "위로" else "아래로"} 옮겼습니다."
    MelodyVariation.ENDING -> {
        val direction = if (endingShift > 0) "높습니다" else "낮습니다"
        "끝 바꿈: 마지막 음이 ${if (MelodyVariation.MOVED in answer) "옮긴 자리보다" else "처음보다"} $direction."
    }

    MelodyVariation.RHYTHM -> "리듬 바꿈: 전체 길이는 같고 음마다 길고 짧음이 달라졌습니다."
    MelodyVariation.INVERTED -> "뒤집음: 첫 음에서 올라가던 만큼 내려가고, 내려가던 만큼 올라갑니다."
    MelodyVariation.STRETCHED -> "늘임: 모든 음이 두 배로 길어졌습니다."
}
