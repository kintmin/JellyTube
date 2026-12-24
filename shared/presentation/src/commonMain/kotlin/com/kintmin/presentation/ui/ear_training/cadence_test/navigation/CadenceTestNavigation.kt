package com.kintmin.presentation.ui.ear_training.cadence_test.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavOptions
import androidx.navigation.compose.composable
import com.kintmin.presentation.ui.ear_training.cadence_test.CadenceTestScreen
import kotlinx.serialization.Serializable

@Serializable
object CadenceTestScreenRoute

fun NavController.navigateToCadenceTestScreen(navOptions: NavOptions) = navigate(CadenceTestScreenRoute, navOptions)

fun NavGraphBuilder.cadenceTestScreen(navigateToBack: () -> Unit) {
    composable<CadenceTestScreenRoute> {
        CadenceTestScreen(navigateToBack = navigateToBack)
    }
}
