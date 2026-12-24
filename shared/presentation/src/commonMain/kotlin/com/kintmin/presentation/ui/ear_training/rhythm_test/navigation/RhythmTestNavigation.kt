package com.kintmin.presentation.ui.ear_training.rhythm_test.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavOptions
import androidx.navigation.compose.composable
import com.kintmin.presentation.ui.ear_training.rhythm_test.RhythmTestScreen
import kotlinx.serialization.Serializable

@Serializable
object RhythmTestScreenRoute

fun NavController.navigateToRhythmTestScreen(navOptions: NavOptions) = navigate(RhythmTestScreenRoute, navOptions)

fun NavGraphBuilder.rhythmTestScreen(navigateToBack: () -> Unit) {
    composable<RhythmTestScreenRoute> {
        RhythmTestScreen(navigateToBack = navigateToBack)
    }
}
