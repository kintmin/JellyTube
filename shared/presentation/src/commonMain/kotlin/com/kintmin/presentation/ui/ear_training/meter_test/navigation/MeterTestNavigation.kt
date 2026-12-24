package com.kintmin.presentation.ui.ear_training.meter_test.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavOptions
import androidx.navigation.compose.composable
import com.kintmin.presentation.ui.ear_training.meter_test.MeterTestScreen
import kotlinx.serialization.Serializable

@Serializable
object MeterTestScreenRoute

fun NavController.navigateToMeterTestScreen(navOptions: NavOptions) = navigate(MeterTestScreenRoute, navOptions)

fun NavGraphBuilder.meterTestScreen(navigateToBack: () -> Unit) {
    composable<MeterTestScreenRoute> {
        MeterTestScreen(navigateToBack = navigateToBack)
    }
}
