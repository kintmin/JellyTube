package com.kintmin.presentation.ui.ear_training.polyrhythm_test.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavOptions
import androidx.navigation.compose.composable
import com.kintmin.presentation.ui.ear_training.polyrhythm_test.PolyrhythmTestScreen
import kotlinx.serialization.Serializable

@Serializable
object PolyrhythmTestScreenRoute

fun NavController.navigateToPolyrhythmTestScreen(navOptions: NavOptions) = navigate(PolyrhythmTestScreenRoute, navOptions)

fun NavGraphBuilder.polyrhythmTestScreen(navigateToBack: () -> Unit) {
    composable<PolyrhythmTestScreenRoute> {
        PolyrhythmTestScreen(navigateToBack = navigateToBack)
    }
}
