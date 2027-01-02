package com.kintmin.presentation.ui.ear_training.arcade

import com.kintmin.domain.ear_training.model.ArcadeGame
import com.kintmin.domain.ear_training.model.SeaCreature

/**
 * [selected] 는 골라 둔 게임이고 null 이면 섞어서 한 판이다. 섞어서 한 판에는 미리 들려줄 [samples] 가 없다. [playingSample] 은
 * 지금 울리는 것의 자리이고, [soundingCell] 은 칸을 채우는 게임에서 울리고 있는 칸이다. [bests] 는 게임마다의 최고 기록이고, 해 보지
 * 않은 것은 없다.
 */
data class ArcadeUiState(
    val selected: ArcadeGame? = null,
    val samples: List<ArcadeSample> = emptyList(),
    val playingSample: Int? = null,
    val soundingCell: Int? = null,
    val bests: Map<ArcadeGame?, Int> = emptyMap(),
    val creature: SeaCreature? = null,
) {
    companion object {
        fun of(game: ArcadeGame?) = ArcadeUiState(selected = game, samples = game?.let(::arcadeSamplesOf).orEmpty())
    }
}
