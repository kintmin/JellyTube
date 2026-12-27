package com.kintmin.presentation.ui.ear_training.bass_line_test.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavOptions
import androidx.navigation.compose.composable
import com.kintmin.presentation.ui.ear_training.bass_line_test.BassLineTestScreen
import kotlinx.serialization.Serializable

@Serializable
object BassLineTestScreenRoute

fun NavController.navigateToBassLineTestScreen(navOptions: NavOptions) = navigate(BassLineTestScreenRoute, navOptions)

fun NavGraphBuilder.bassLineTestScreen(navigateToBack: () -> Unit) {
    composable<BassLineTestScreenRoute> {
        BassLineTestScreen(navigateToBack = navigateToBack)
    }
}
