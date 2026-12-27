package com.kintmin.presentation.ui.ear_training.interval_test.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavOptions
import androidx.navigation.compose.composable
import com.kintmin.presentation.ui.ear_training.interval_test.IntervalTestScreen
import kotlinx.serialization.Serializable

@Serializable
object IntervalTestScreenRoute

fun NavController.navigateToIntervalTestScreen(navOptions: NavOptions) = navigate(IntervalTestScreenRoute, navOptions)

fun NavGraphBuilder.intervalTestScreen(navigateToBack: () -> Unit) {
    composable<IntervalTestScreenRoute> {
        IntervalTestScreen(navigateToBack = navigateToBack)
    }
}
