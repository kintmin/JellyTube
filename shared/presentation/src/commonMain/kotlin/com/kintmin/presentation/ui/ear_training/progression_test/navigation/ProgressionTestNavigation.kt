package com.kintmin.presentation.ui.ear_training.progression_test.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavOptions
import androidx.navigation.compose.composable
import com.kintmin.presentation.ui.ear_training.progression_test.ProgressionTestScreen
import kotlinx.serialization.Serializable

@Serializable
object ProgressionTestScreenRoute

fun NavController.navigateToProgressionTestScreen(navOptions: NavOptions) = navigate(ProgressionTestScreenRoute, navOptions)

fun NavGraphBuilder.progressionTestScreen(navigateToBack: () -> Unit) {
    composable<ProgressionTestScreenRoute> {
        ProgressionTestScreen(navigateToBack = navigateToBack)
    }
}
