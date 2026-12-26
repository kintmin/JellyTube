package com.kintmin.presentation.ui.ear_training.polyrhythm_test

import com.kintmin.domain.ear_training.model.Polyrhythm

private val Int.countName: String get() = listOf("하나", "둘", "셋", "넷", "다섯")[this - 1]

internal val Polyrhythm.label: String get() = "${upper.countName} 대 ${lower.countName}"

internal val Polyrhythm.ratioText: String get() = "$upper 대 $lower"

/** 채점한 뒤에 알려 주는, 한 바퀴에서 소리가 엇갈리는 차례. */
internal val Polyrhythm.weaveText: String
    get() = onsets.joinToString { onset ->
        when {
            onset.lowerOrder == null -> "높음"
            onset.upperOrder == null -> "낮음"
            else -> "함께"
        }
    }
