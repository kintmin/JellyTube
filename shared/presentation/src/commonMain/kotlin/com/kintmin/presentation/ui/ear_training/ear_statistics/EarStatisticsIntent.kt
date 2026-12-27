package com.kintmin.presentation.ui.ear_training.ear_statistics

import com.kintmin.domain.ear_training.model.SoundKind

sealed interface EarStatisticsIntent {

    data class OnSelectKind(val kind: SoundKind) : EarStatisticsIntent
}
