package com.kintmin.presentation.ui.ear_training.arcade

import com.kintmin.domain.ear_training.model.ArcadeGame

/** [bests] 는 게임마다의 최고 기록이고, 열쇠가 null 이면 섞어서 한 판이다. 아직 읽지 못했으면 [bests] 가 null 이다. */
data class ArcadeUiState(val bests: Map<ArcadeGame?, Int>? = null)
