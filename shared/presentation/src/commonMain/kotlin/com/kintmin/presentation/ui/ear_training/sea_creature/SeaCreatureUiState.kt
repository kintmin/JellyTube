package com.kintmin.presentation.ui.ear_training.sea_creature

import com.kintmin.domain.ear_training.model.AchievementStatus
import com.kintmin.domain.ear_training.model.SeaCreatureGrowth

/** [achievements] 는 아직 읽지 못했으면 null 이다. */
data class SeaCreatureUiState(val growth: SeaCreatureGrowth, val achievements: AchievementStatus? = null)
