package com.kintmin.presentation.ui.ear_training.common

import com.kintmin.domain.ear_training.model.CountedBeat
import com.kintmin.domain.ear_training.model.EarTestPart
import com.kintmin.domain.ear_training.model.EarTestStep
import com.kintmin.domain.ear_training.model.Tonality

interface EarTestUiState {

    val phase: Phase
    val isCorrect: Boolean
    val canProceed: Boolean

    /** 문제 앞에 으뜸음을 알려 주는 조. 알려 주지 않으면 null 이다. */
    val leadInTonality: Tonality?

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

    /**
     * [countdown] 은 예비 박의 남은 수다. 문제가 시작하는 박이면 0 이다. [countedBeat] 은 풀이와 함께 세는 박이고, [cell] 은
     * 칸에 옮겨 찍는 문제에서 울리고 있는 칸이다.
     */
    data class Sounding(
        val part: EarTestPart,
        val isLeadIn: Boolean,
        val countdown: Int? = null,
        val countedBeat: CountedBeat? = null,
        val step: EarTestStep? = null,
        val cell: Int? = null,
    )
}
