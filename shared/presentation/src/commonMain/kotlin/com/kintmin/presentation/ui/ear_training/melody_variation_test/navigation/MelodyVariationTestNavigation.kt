package com.kintmin.presentation.ui.ear_training.melody_variation_test.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavOptions
import androidx.navigation.compose.composable
import com.kintmin.presentation.ui.ear_training.melody_variation_test.MelodyVariationTestScreen
import kotlinx.serialization.Serializable

@Serializable
object MelodyVariationTestScreenRoute

fun NavController.navigateToMelodyVariationTestScreen(navOptions: NavOptions) = navigate(MelodyVariationTestScreenRoute, navOptions)

fun NavGraphBuilder.melodyVariationTestScreen(navigateToBack: () -> Unit) {
    composable<MelodyVariationTestScreenRoute> {
        MelodyVariationTestScreen(navigateToBack = navigateToBack)
    }
}
