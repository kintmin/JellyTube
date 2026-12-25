package com.kintmin.presentation.ui.ear_training.interval_test

import com.kintmin.domain.ear_training.model.EarInterval
import com.kintmin.domain.ear_training.model.EarInterval.MAJOR_SECOND
import com.kintmin.domain.ear_training.model.EarInterval.MAJOR_SEVENTH
import com.kintmin.domain.ear_training.model.EarInterval.MAJOR_SIXTH
import com.kintmin.domain.ear_training.model.EarInterval.MAJOR_THIRD
import com.kintmin.domain.ear_training.model.EarInterval.MINOR_SECOND
import com.kintmin.domain.ear_training.model.EarInterval.MINOR_SEVENTH
import com.kintmin.domain.ear_training.model.EarInterval.MINOR_SIXTH
import com.kintmin.domain.ear_training.model.EarInterval.MINOR_THIRD
import com.kintmin.domain.ear_training.model.EarInterval.OCTAVE
import com.kintmin.domain.ear_training.model.EarInterval.PERFECT_FIFTH
import com.kintmin.domain.ear_training.model.EarInterval.PERFECT_FOURTH
import com.kintmin.domain.ear_training.model.EarInterval.TRITONE

internal val EarInterval.label: String
    get() = when (this) {
        MINOR_SECOND -> "단2도"
        MAJOR_SECOND -> "장2도"
        MINOR_THIRD -> "단3도"
        MAJOR_THIRD -> "장3도"
        PERFECT_FOURTH -> "완전4도"
        TRITONE -> "트라이톤"
        PERFECT_FIFTH -> "완전5도"
        MINOR_SIXTH -> "단6도"
        MAJOR_SIXTH -> "장6도"
        MINOR_SEVENTH -> "단7도"
        MAJOR_SEVENTH -> "장7도"
        OCTAVE -> "옥타브"
    }

internal val EarInterval.sizeText: String get() = "반음 ${semitones}개"

/** 장조에서 만나는 자리. 맨 앞은 풀이에서 들려주는 자리다. */
internal val EarInterval.placeText: String
    get() = when (this) {
        MINOR_SECOND -> "시와 도, 미와 파 사이입니다."
        MAJOR_SECOND -> "도와 레, 레와 미, 파와 솔 사이 등입니다."
        MINOR_THIRD -> "미와 솔, 레와 파, 라와 도 사이 등입니다."
        MAJOR_THIRD -> "도와 미, 파와 라, 솔과 시 사이입니다."
        PERFECT_FOURTH -> "솔과 도, 도와 파, 레와 솔 사이 등입니다."
        TRITONE -> "파와 시 사이이고, 증4도나 감5도라고도 부릅니다."
        PERFECT_FIFTH -> "도와 솔, 레와 라, 파와 도 사이 등입니다."
        MINOR_SIXTH -> "미와 도, 라와 파, 시와 솔 사이입니다."
        MAJOR_SIXTH -> "도와 라, 레와 시, 솔과 미 사이 등입니다."
        MINOR_SEVENTH -> "솔과 파, 레와 도, 미와 레 사이 등입니다."
        MAJOR_SEVENTH -> "도와 시, 파와 미 사이입니다."
        OCTAVE -> "도와 그 위의 도처럼 이름이 같은 두 음입니다."
    }
