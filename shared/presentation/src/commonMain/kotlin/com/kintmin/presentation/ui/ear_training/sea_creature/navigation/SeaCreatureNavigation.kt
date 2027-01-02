package com.kintmin.presentation.ui.ear_training.sea_creature.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavOptions
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import com.kintmin.domain.ear_training.model.SeaCreatureGrowth
import com.kintmin.presentation.ui.ear_training.sea_creature.SeaCreatureScreen
import kotlinx.serialization.Serializable

/** [lengthMillimeters] 는 기록을 읽기 전의 첫 프레임에 쓴다. [isSharing] 이면 공유할 그림부터 연다. */
@Serializable
data class SeaCreatureScreenRoute(
    val lengthMillimeters: Int = SeaCreatureGrowth().lengthMillimeters,
    val isSharing: Boolean = false,
)

fun NavController.navigateToSeaCreatureScreen(
    navOptions: NavOptions,
    growth: SeaCreatureGrowth = SeaCreatureGrowth(),
    isSharing: Boolean = false,
) = navigate(SeaCreatureScreenRoute(growth.lengthMillimeters, isSharing), navOptions)

fun NavGraphBuilder.seaCreatureScreen(navigateToBack: () -> Unit) {
    composable<SeaCreatureScreenRoute> { entry ->
        SeaCreatureScreen(navigateToBack = navigateToBack, isSharing = entry.toRoute<SeaCreatureScreenRoute>().isSharing)
    }
}
