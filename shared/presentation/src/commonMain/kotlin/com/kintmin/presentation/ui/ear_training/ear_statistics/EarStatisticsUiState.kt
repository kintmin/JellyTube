package com.kintmin.presentation.ui.ear_training.ear_statistics

import com.kintmin.domain.ear_training.model.EarStatistics
import com.kintmin.domain.ear_training.model.SoundKind

/** [statistics] 가 null 이면 아직 읽지 못한 것이다. */
data class EarStatisticsUiState(val statistics: List<EarStatistics>? = null, val selectedKind: SoundKind? = null) {

    /** 고른 적이 없으면 첫 종류를 보여 준다. */
    val shown: EarStatistics? get() = statistics?.run { find { it.kind == selectedKind } ?: firstOrNull() }
}
