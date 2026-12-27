package com.kintmin.presentation.ui.main.music_lab

import com.kintmin.domain.ear_training.model.AchievementStatus
import com.kintmin.domain.ear_training.model.SeaCreatureGrowth
import com.kintmin.domain.ear_training.model.Training

/**
 * [arcadeBest] 는 섞어서 한 판의 최고 기록이고, 해 보지 않았으면 null 이다. 나머지는 아직 읽지 못했으면 null 이다.
 */
data class MusicLabUiState(
    val growth: SeaCreatureGrowth? = null,
    val achievements: AchievementStatus? = null,
    val arcadeBest: Int? = null,
    val training: Training? = null,
)
