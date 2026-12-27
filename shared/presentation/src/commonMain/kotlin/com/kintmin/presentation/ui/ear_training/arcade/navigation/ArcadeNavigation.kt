package com.kintmin.presentation.ui.ear_training.arcade.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavOptions
import androidx.navigation.compose.composable
import com.kintmin.domain.ear_training.model.ArcadeGame
import com.kintmin.presentation.ui.ear_training.arcade.ArcadeScreen
import kotlinx.serialization.Serializable

@Serializable
object ArcadeScreenRoute

fun NavController.navigateToArcadeScreen(navOptions: NavOptions) = navigate(ArcadeScreenRoute, navOptions)

fun NavGraphBuilder.arcadeScreen(navigateToBack: () -> Unit, navigateToRun: (ArcadeGame?) -> Unit) {
    composable<ArcadeScreenRoute> {
        ArcadeScreen(navigateToBack = navigateToBack, navigateToRun = navigateToRun)
    }
}
