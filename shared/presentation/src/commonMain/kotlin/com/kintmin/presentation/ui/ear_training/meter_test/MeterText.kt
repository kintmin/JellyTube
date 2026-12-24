package com.kintmin.presentation.ui.ear_training.meter_test

import com.kintmin.domain.ear_training.model.Meter

internal val Meter.label: String
    get() = when (this) {
        Meter.FOUR -> "4박자"
        Meter.THREE -> "3박자"
        Meter.SIX_EIGHT -> "6/8박자"
    }

/** 화면 낭독기가 빗금을 나눗셈으로 읽지 않게 한다. */
internal val Meter.spokenLabel: String get() = if (this == Meter.SIX_EIGHT) "8분의 6박자" else label

internal val Meter.groupText: String
    get() = when (this) {
        Meter.FOUR -> "네 박 묶음"
        Meter.THREE -> "세 박 묶음"
        Meter.SIX_EIGHT -> "셋씩 두 묶음"
    }

/** 채점한 뒤에 알려 주는 세는 법. */
internal val Meter.countingText: String
    get() = when (this) {
        Meter.FOUR -> "하나, 둘, 셋, 넷을 세면 센박이 돌아옵니다."
        Meter.THREE -> "하나, 둘, 셋을 세면 센박이 돌아옵니다. 왈츠가 이 박자입니다."
        Meter.SIX_EIGHT -> "빠르게 여섯을 세면 하나와 넷에 센박이 옵니다. 3박자는 둘씩 세 번, 6/8박자는 셋씩 두 번 묶입니다."
    }
