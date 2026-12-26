package com.kintmin.presentation.ui.ear_training.common

import com.kintmin.domain.ear_training.model.EarTestLevel
import com.kintmin.domain.ear_training.model.EarTestPart
import com.kintmin.domain.ear_training.model.EarTestStep
import com.kintmin.domain.ear_training.model.Tonality
import com.kintmin.presentation.ui.ear_training.common.EarTestUiState.Phase

internal const val TONIC_CHORDS_LABEL = "준비 화음"

/** 으뜸음을 알려 주는 동안의 제목. 화음이 울릴 때부터 으뜸음이라고 하면 어느 소리인지 알 수 없다. */
internal fun EarTestUiState.tonicTitleIn(tonality: Tonality): String? = when (sounding?.step) {
    EarTestStep.TonicChords -> "${TONIC_CHORDS_LABEL}입니다"
    EarTestStep.Tonic -> "이 음이 ${tonality.tonicName}입니다"
    else -> null
}

/** 문제를 들려주는 동안에만 울리는 것. 풀이는 문제와 차례가 다르다. */
internal val EarTestUiState.questionStep: EarTestStep? get() = sounding?.takeIf { it.part != EarTestPart.SOLUTION }?.step

/**
 * 칸에 옮겨 찍는 문제에서 지금 강조할 칸. 풀기 전에 칸까지 따라가면 소리가 날 때 켜진 칸을 찍기만 하면 되므로 박까지만
 * 알리고, 난이도가 오르면 그것도 줄인다.
 */
internal fun EarTestUiState.soundingCells(level: EarTestLevel, cellsPerBeat: Int, cellsPerBar: Int): IntRange? {
    val cell = sounding?.cell ?: return null
    if (phase == Phase.GRADED) return cell..cell
    val beatStart = cell - cell % cellsPerBeat
    val beat = beatStart until beatStart + cellsPerBeat
    return when (level) {
        EarTestLevel.BEGINNER -> beat
        EarTestLevel.INTERMEDIATE -> beat.takeIf { beatStart % cellsPerBar == 0 }
        EarTestLevel.ADVANCED -> null
    }
}
