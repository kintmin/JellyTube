package com.kintmin.presentation.ui.ear_training.common

import com.kintmin.domain.ear_training.model.EarTestPart

interface EarTestUiState {

    val phase: Phase
    val isCorrect: Boolean
    val canProceed: Boolean

    /** 문제 앞에 도를 알려 주는 소리가 붙는다. */
    val hasLeadIn: Boolean

    val parts: List<EarTestPart>
    val sounding: Sounding?
    val gradedCount: Int
    val correctCount: Int

    enum class Phase {
        /** 첫 문제를 아직 들려주지 않았다. */
        READY,
        ANSWERING,
        GRADED,
    }

    data class Sounding(val part: EarTestPart, val isLeadIn: Boolean)
}
