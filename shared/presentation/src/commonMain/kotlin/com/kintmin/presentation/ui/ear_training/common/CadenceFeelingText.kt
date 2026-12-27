package com.kintmin.presentation.ui.ear_training.common

import com.kintmin.domain.ear_training.model.Cadence

internal val Cadence.feeling: String
    get() = when (this) {
        Cadence.AUTHENTIC -> "완전히 끝난다"
        Cadence.HALF -> "더 이어질 것 같다"
        Cadence.DECEPTIVE -> "끝날 듯 비껴간다"
        Cadence.PLAGAL -> "부드럽게 끝난다"
    }
