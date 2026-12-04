package com.kintmin.presentation.ui.listening_mode.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavOptions
import androidx.navigation.compose.composable
import com.kintmin.presentation.ui.listening_mode.ListeningModeScreen
import kotlinx.serialization.Serializable

@Serializable
object ListeningModeScreenRoute

fun NavController.navigateToListeningModeScreen(
    navOptions: NavOptions,
) = navigate(ListeningModeScreenRoute, navOptions)

fun NavGraphBuilder.listeningModeScreen(
    navigateToBack: () -> Unit,
) {
    composable<ListeningModeScreenRoute> {
        ListeningModeScreen(navigateToBack = navigateToBack)
    }
}
