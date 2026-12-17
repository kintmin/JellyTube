package com.kintmin.presentation.ui.year_in_listening.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavOptions
import androidx.navigation.compose.composable
import com.kintmin.presentation.ui.year_in_listening.YearInListeningScreen
import kotlinx.serialization.Serializable

@Serializable
object YearInListeningScreenRoute

fun NavController.navigateToYearInListeningScreen(
    navOptions: NavOptions,
) = navigate(YearInListeningScreenRoute, navOptions)

fun NavGraphBuilder.yearInListeningScreen(
    navigateToBack: () -> Unit,
) {
    composable<YearInListeningScreenRoute> {
        YearInListeningScreen(navigateToBack = navigateToBack)
    }
}
