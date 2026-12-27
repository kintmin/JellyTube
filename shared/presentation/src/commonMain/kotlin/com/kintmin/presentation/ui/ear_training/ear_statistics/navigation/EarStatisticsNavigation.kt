package com.kintmin.presentation.ui.ear_training.ear_statistics.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavOptions
import androidx.navigation.compose.composable
import com.kintmin.presentation.ui.ear_training.ear_statistics.EarStatisticsScreen
import kotlinx.serialization.Serializable

@Serializable
object EarStatisticsScreenRoute

fun NavController.navigateToEarStatisticsScreen(navOptions: NavOptions) = navigate(EarStatisticsScreenRoute, navOptions)

fun NavGraphBuilder.earStatisticsScreen(navigateToBack: () -> Unit) {
    composable<EarStatisticsScreenRoute> {
        EarStatisticsScreen(navigateToBack = navigateToBack)
    }
}
