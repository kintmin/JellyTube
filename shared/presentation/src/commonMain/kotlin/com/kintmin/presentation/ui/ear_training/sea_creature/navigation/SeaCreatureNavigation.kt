package com.kintmin.presentation.ui.ear_training.sea_creature.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavOptions
import androidx.navigation.compose.composable
import com.kintmin.domain.ear_training.model.SeaCreatureGrowth
import com.kintmin.presentation.ui.ear_training.sea_creature.SeaCreatureScreen
import kotlinx.serialization.Serializable

/** [lengthMillimeters] 는 기록을 읽기 전의 첫 프레임에 쓴다. */
@Serializable
data class SeaCreatureScreenRoute(val lengthMillimeters: Int = SeaCreatureGrowth().lengthMillimeters)

fun NavController.navigateToSeaCreatureScreen(
    navOptions: NavOptions,
    growth: SeaCreatureGrowth = SeaCreatureGrowth(),
) = navigate(SeaCreatureScreenRoute(growth.lengthMillimeters), navOptions)

fun NavGraphBuilder.seaCreatureScreen(navigateToBack: () -> Unit) {
    composable<SeaCreatureScreenRoute> {
        SeaCreatureScreen(navigateToBack = navigateToBack)
    }
}
